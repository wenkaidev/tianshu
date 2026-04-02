package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * 🌟 天枢 - 全局日志初始化过滤器 (首发节点)
 * 职责：生成请求流水号、提取/生成链路追踪ID、记录起始时间、植入 MDC
 */
@Slf4j
@Component
public class GlobalLogInitFilter implements TianShuFilter {

    // 分布式链路追踪的标准 Header (如 Zipkin/Sleuth 使用的 X-B3-TraceId，SkyWalking 可能是 sw8)
    private static final String TRACE_ID_HEADER = "X-B3-TraceId";

    @Override
    public int getOrder() {
        return -100; // 极小的负数，绝对保证它是责任链上第一个被执行的 Filter
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        // 1. 从当前异步线程中安全获取上下文
        TianShuContext context = TianShuContextHolder.getContext();

        // 2. 提取或生成全局链路追踪 TraceId
        String traceId = extractOrGenerateTraceId(context);
        context.setTraceId(traceId);

        // 3. 记录网关核心引擎开始处理的绝对时间 (用于最终计算 costTime)
        context.setStartTime(System.currentTimeMillis());

        // 将 TraceId 注入 SLF4J 的 MDC
        MDC.put("traceId", traceId);

        try {
            // 打印网关的第一条正式日志！(这行日志会自动带上 MDC 里的 traceId)
            log.info("[TianShu Gateway] 🚀 请求进入责任链, Path: {}",context.getRequestPath());

            // 4. 核心：放行！把接力棒交给下一个 Filter（如 LogicalRouteMatchFilter）
            chain.doFilter();

        } finally {
            // 5. 收尾清理
            // 由于底层的 tianshuAsyncExecutor 线程池是复用的，
            // 责任链跑完后，必须清理当前线程的 MDC，否则下一个请求复用该线程时，会串用上一个请求的 traceId！
            MDC.remove("traceId");
        }
    }

    /**
     * 尝试从 HTTP Header 中提取外部传入的 TraceId，如果没有则自己生成一个
     */
    private String extractOrGenerateTraceId(TianShuContext context) {
        if (context.getRequestHeaders() != null) {
            // 尝试精确获取
            String headerTraceId = context.getRequestHeaders().get(TRACE_ID_HEADER);

            // 尝试忽略大小写获取 (很多时候经过 Nginx 或前端转发，Header 大小写会变)
            if (!StringUtils.hasText(headerTraceId)) {
                headerTraceId = context.getRequestHeaders().get(TRACE_ID_HEADER.toLowerCase());
            }

            if (StringUtils.hasText(headerTraceId)) {
                return headerTraceId;
            }
        }
        // 如果前端或上游没传，说明网关就是整个微服务调用链的第一跳，主动生成一个 TraceId
        return UUID.randomUUID().toString().replace("-", "");
    }
}