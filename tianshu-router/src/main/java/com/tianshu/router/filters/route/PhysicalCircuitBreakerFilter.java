package com.tianshu.router.filters.route;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.Tracer;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 天枢 - 物理接口隔离与熔断降级过滤器
 */
@Slf4j
@Component
public class PhysicalCircuitBreakerFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 90; // 排在负责调用 Invoker 的 ProtocolRouteFilter 之前
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();

        // 如果前面已经被挡板(Mock)拦截了，或者没有物理配置，直接放行
        if (context.getPhysicalApiConfig() == null || context.getPhysicalRespBody() != null) {
            chain.doFilter();
            return;
        }

        String resourceName = "PHYSICAL_" + context.getPhysicalApiConfig().getPhysicalCode();
        Entry entry = null;

        try {
            // 1. 申请 Sentinel 同步令牌
            entry = SphU.entry(resourceName);

            // 2. 执行后续的 Filter 链！
            chain.doFilter();

            // 3. 检查上下文中是否有内部约定的异常状态（如果有的话也算一次错误）
            if (TianShuStatusEnum.getHttpStatusByCode(context.getStatusCode()) != 200) {
                // 如果下游返回了 500 之类的，手动给 Sentinel 记一笔坏账
                Tracer.traceEntry(new RuntimeException("业务状态异常: " + context.getStatusCode()), entry);
            }

        } catch (BlockException e) {
            // ==========================================
            // 场景 A：触发熔断！请求根本没发出去，被 Sentinel 直接拦截
            // ==========================================
            log.warn("[Circuit Breaker] 物理接口 {} 已触发熔断保护！", resourceName);

            context.markError(TianShuStatusEnum.BLOCKED.getCode(), "下游物理通道异常，已触发网关熔断保护");
            // 伪造熔断报文，让后置渲染引擎去处理
            context.setPhysicalRespBody("{\"gateway_code\": 503, \"msg\": \"物理接口已熔断\"}");

            // 注意：被熔断时不再执行 chain.doFilter()，请求到此为止。

        } catch (Throwable t) {
            // ==========================================
            // 场景 B：真实网络异常！请求发出去了，但超时或报错了
            // ==========================================
            // 从 HttpProtocolInvoker 抛出的 IOException 会一路冒泡到这里被抓住！

            if (entry != null) {
                // 把网络异常“喂”给 Sentinel，让它计算错误率！
                Tracer.traceEntry(t, entry);
            }

            log.error("[Circuit Breaker] 物理接口 {} 网络调用异常: {}", resourceName, t.getMessage());
            context.markError(TianShuStatusEnum.UNKNOWN.getCode(), "网关请求下游网络异常");

        } finally {
            // 4. 无论成功失败，最后必须释放令牌闭环
            if (entry != null) {
                entry.exit();
            }
        }
    }
}