package com.tianshu.router.filters.pre;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.cache.TianShuRedisManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 *  天枢 - 分布式幂等校验拦截器
 *  职责：拦截重复提交的请求，保护下游业务系统
 */
@Slf4j
@Component
public class IdempotencyFilter implements TianShuFilter {

    private final TianShuRedisManager redisManager;
    
    // 幂等 Key 的前缀
    private static final String IDEMPOTENT_PREFIX = "tianshu:idempotent:";
    // 请求 ID 在 Header 中的标准名称
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    // 幂等窗口期（秒）
    private static final long IDEMPOTENT_TTL_SECONDS = 300; // 5 分钟

    public IdempotencyFilter(TianShuRedisManager redisManager) {
        this.redisManager = redisManager;
    }

    @Override
    public int getOrder() {
        return 15; // 在寻址之后，前置策略之前
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();

        // 1. 从 Header 强制提取业务方传入的 RequestId（兼容大小写）
        Map<String, String> headers = context.getRequestHeaders();
        String requestId = headers.get(REQUEST_ID_HEADER);
        if (!StringUtils.hasText(requestId)) {
            requestId = headers.get(REQUEST_ID_HEADER.toLowerCase()); // Tomcat 会转为小写
        }
        if (!StringUtils.hasText(requestId)) {
            requestId = headers.get(REQUEST_ID_HEADER.toUpperCase()); // 其他容器可能保持大写
        }
        
        if (!StringUtils.hasText(requestId)) {
            // 调用方没传 RequestId，直接打回！
            log.error("[Idempotency] Missing required header: {}", REQUEST_ID_HEADER);
            context.markError(TianShuStatusEnum.ERROR.getCode(),"Missing required header: " + REQUEST_ID_HEADER);
            return;
        }

        // 把调用方传来的 RequestId 存入上下文，方便后续记日志和透传给下游
        context.setRequestId(requestId);

        // 2. 核心：利用 TianShuRedisManager 进行并发拦截
        String logicalCode = context.getLogicalApiConfig() != null 
            ? context.getLogicalApiConfig().getLogicalCode() 
            : "unknown";
        
        String redisKey = IDEMPOTENT_PREFIX + logicalCode + ":" + requestId;
        
        // 使用封装好的 SETNX 原子操作
        Boolean isFirstRequest = redisManager.trySetNx(redisKey, "PROCESSING", IDEMPOTENT_TTL_SECONDS);

        if (Boolean.TRUE.equals(isFirstRequest)) {
            // 拿到锁了！这是第一次请求，放行！
            log.info("[Idempotency] 请求 {} 幂等校验通过，logicalCode: {}", requestId, logicalCode);
            
            try {
                chain.doFilter();
            } catch (Exception e) {
                log.error("[Idempotency] 请求执行失败，RequestId: {}", requestId, e);
                throw e;
            }
            // 保持 Key 存在直到 TTL 过期，这样在 TTL 内的重复请求都会被拦截
        } else {
            // 没拿到锁！说明短时间内已经有相同的 RequestId 进来了
            log.warn("[Idempotency] 拦截到重复请求，RequestId: {}, logicalCode: {}", requestId, logicalCode);
            context.markError(TianShuStatusEnum.BLOCKED.getCode(),"请勿重复提交请求");
            // 直接 return，中断责任链！
        }
    }
}
