package com.tianshu.router.filters.pre;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.LogicalApiConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 天枢 - 逻辑层挡板(Mock)过滤器
 * 职责：检查逻辑接口是否开启了 Mock。如果开启，直接返回 Mock 报文并中断责任链。
 */
@Slf4j
@Component
public class LogicalMockFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 20; // 紧随 LogicalRouteMatchFilter 之后执行
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        // 1. 从 ThreadLocal 获取极速上下文
        TianShuContext context = TianShuContextHolder.getContext();

        // 2. 拿到在上一关（Order 10）刚刚从缓存里挂载好的只读配置对象
        LogicalApiConfig logicalApi = context.getLogicalApiConfig();

        // 防呆校验：理论上不会为空，因为前面的 Filter 如果没查到路由早就抛错拦截了
        if (logicalApi == null) {
            chain.doFilter();
            return;
        }

        // 3. 核心判断：是否开启了逻辑层挡板 (约定 1 为开启，0 为关闭)
        if (Integer.valueOf(1).equals(logicalApi.getIsMock())) {

            // a. 提取后台配置的 Mock JSON 字符串
            String mockResponse = logicalApi.getMockResponse();

            // b. 直接一步到位，将 Mock 数据作为最终报文塞给平台响应！
            // (因为逻辑层 Mock 模拟的是整个接口的最终返回，所以连后面的 ResponseRenderFilter 都不需要走了)
            context.setPlatformRespBody(StringUtils.hasText(mockResponse) ? mockResponse : "{\"code\":\"200\",\"msg\":\"Default Logical Mock\"}");

            // c. 标记最终状态，供日志组件和外部统计大盘使用
            context.setStatusCode(TianShuStatusEnum.MOCK.getCode());
            context.setPhysicalCostTime(0); // 没有发生网络外呼，耗时为 0

            log.info("[TianShu Mock] 命中逻辑层挡板, ApiCode: {}, 责任链提前终止", logicalApi.getLogicalCode());

            // 只要这里 return 了，请求就会立刻跳到 TianShuEngine 的 whenComplete 环节去记日志和返回前端。
            return;
        }

        // 5. 没有开启挡板，正常放行，请求继续往下走（如去执行前置 Groovy 策略）
        chain.doFilter();
    }
}