package com.tianshu.router.core.engine;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.dao.entity.TransactionLog;
import com.tianshu.router.core.chain.DefaultTianShuFilterChain;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.ContextAwareSupplier;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.metrics.RedisMetricsReporter;
import com.tianshu.router.logging.AsyncLogProcessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * 天枢网关总调度引擎
 * 入口：组装 CompletableFuture，启动责任链
 */
@Slf4j
@Service
public class TianShuEngine {

    @Autowired
    private Executor tianshuAsyncExecutor;

    @Autowired
    private List<TianShuFilter> allFilters;

    @Autowired
    private AsyncLogProcessor asyncLogProcessor;

    @Autowired
    private RedisMetricsReporter redisMetricsReporter;

    /**
     * 网关核心调度入口
     * Controller 收到请求后，只需调用 return tianShuEngine.process();
     * 
     * @param context 天枢上下文
     * @return CompletableFuture<TianShuContext> 异步返回执行结果
     */
    public CompletableFuture<TianShuContext> process(TianShuContext context) {

        // 步骤 1：使用 ContextAwareSupplier 包装任务，确保异步线程能拿到 ThreadLocal
        return CompletableFuture.supplyAsync(new ContextAwareSupplier<>(() -> {
            
            // 此时已经在异步线程中了！通过 Holder 获取当前请求的上下文
            TianShuContext ctx = TianShuContextHolder.getContext();
            
            try {
                // 步骤 2：每次请求必须 new 一个崭新的责任链游标对象
                TianShuFilterChain chain = new DefaultTianShuFilterChain(allFilters);
                
                // 步骤 3：启动引擎！
                chain.doFilter();
                
            } catch (Exception e) {
                // 顶级全局异常兜底：防止某个 Filter 发生了未捕获的空指针等严重 Bug 导致网关卡死
                String traceId = ctx != null ? ctx.getTraceId() : "N/A";
                log.error("[TianShu Engine] 责任链执行发生严重系统级异常，请求中断：{}", traceId, e);
                if (ctx != null) {
                    ctx.markError(TianShuStatusEnum.ERROR.getCode(),"Gateway Internal Engine Error: " + e.getMessage());
                }
            }
            
            return ctx; // 返回给后面的 whenComplete 使用
            
        }), tianshuAsyncExecutor)
        
        // 步骤 4：生命周期的终结 —— 无论责任链是完美走完，还是抛出异常，必定会执行这里！
        .whenComplete((ctx, exception) -> {
            
            // 1. 如果 CompletableFuture 本身抛出了不可预知的异常
            if (exception != null) {
                log.error("[TianShu Engine] CompletableFuture 发生底层调度异常", exception);
                if (ctx != null) {
                    ctx.markError(TianShuStatusEnum.ERROR.getCode(),"Async Dispatch Error");
                }
            }
            
            // 防御性检查：如果 ctx 为 null，直接返回，避免后续 NPE
            if (ctx == null) {
                log.error("[TianShu Engine] 上下文为 null，无法继续处理");
                return;
            }

            // 将 finalContext 和 总耗时 喂给打点器
            redisMetricsReporter.report(ctx, ctx.getCostTime());

            // 2. 将最终的上下文数据组装成日志实体
            TransactionLog logEntity = buildLogEntity(ctx);
            
            // 3. 甩给异步日志追加器，让它慢慢去写数据库！
            if (logEntity != null) {
                asyncLogProcessor.offer(logEntity);
            }
        });
    }

    /**
     * 将 Context 转换为日志实体的简单组装方法
     * 
     * @param context 天枢上下文
     * @return 交易日志实体
     */
    private TransactionLog buildLogEntity(TianShuContext context) {

        if (context.getLogicalApiConfig() == null) {
            return null;
        }
        TransactionLog entity = new TransactionLog();

        entity.setProjectCode(context.getLogicalApiConfig().getProjectCode());
        entity.setLogicalCode(context.getLogicalApiConfig().getLogicalCode());
        entity.setRequestId(context.getRequestId());
        entity.setTraceId(context.getTraceId());
        entity.setClientIp(context.getClientIp());
        entity.setGatewayIp(context.getGatewayIp());
        entity.setStatusCode(context.getStatusCode());
        entity.setErrorMsg(context.getErrorMsg());

        if (context.getRouteMappingConfig() != null) {
            entity.setMappingCode(context.getRouteMappingConfig().getMappingCode());
        }
        
        if (context.getPhysicalApiConfig() != null) {
            entity.setPhysicalCode(context.getPhysicalApiConfig().getPhysicalCode());
        }

        // 截断超长异常堆栈，防止超过数据库 TEXT 字段长度
        if (entity.getErrorMsg() != null && entity.getErrorMsg().length() > 2000) {
            entity.setErrorMsg(entity.getErrorMsg().substring(0, 2000) + "...");
        }
        
        // 四大报文字段需要根据实际业务填充
        entity.setPlatformReq(context.getPlatformReqBody());
        entity.setPhysicalReq(context.getPhysicalReqBody());
        entity.setPhysicalResp(context.getPhysicalRespBody());
        entity.setPlatformResp(context.getPlatformRespBody());

        entity.setRetryCount(0); // 重试次数

        // 计算总耗时
        if (context.getCostTime() != null) {
            entity.setCostTime(context.getCostTime().intValue());
        }
        entity.setPhysicalCostTime((int) context.getPhysicalCostTime());
        
        return entity;
    }
}
