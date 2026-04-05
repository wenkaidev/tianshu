package com.tianshu.router.filters.route;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 天枢 - 物理层挡板(Mock)过滤器
 * 职责：模拟下游物理接口的返回报文。
 * 核心区别：它不会中断责任链，而是将数据塞入 physicalRespBody，交由后续的后置 Filter 继续处理。
 */
@Slf4j
@Component
public class PhysicalMockFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 50; // 排在外呼报文组装 (40) 之后，真实网络外呼 (100) 之前
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        PhysicalApiConfig physicalApi = context.getPhysicalApiConfig();

        if (physicalApi == null) {
            chain.doFilter();
            return;
        }

        // 1. 判断该底层物理接口是否开启了 Mock (约定 1 为开启)
        if (Integer.valueOf(1).equals(physicalApi.getIsMock())) {

            // 2. 提取配置的物理层假数据 (比如一段模拟微信支付成功的 XML)
            String mockResponse = physicalApi.getMockResponse();
            String finalMockData = StringUtils.hasText(mockResponse) ? mockResponse : "{\"status\":\"PHYSICAL_MOCK_DEFAULT\"}";

            // 3. 核心动作：将假数据塞入【物理响应报文】字段！
            context.setPhysicalRespBody(finalMockData);
            context.setStatusCode(TianShuStatusEnum.MOCK.getCode());

            // 4. 模拟外呼耗时为 0
            context.setPhysicalCostTime(0);
            context.setPhysicalCostTime(0);

            log.info("[TianShu Mock] 命中物理层挡板, PhysicalApiId: {}, 跳过真实网络调用", physicalApi.getPhysicalCode());

            // ⚠️ 注意：这里不需要显式 return 打断责任链！
            // 因为接下来的 ProtocolRouteFilter会感知到 physicalRespBody 已经有值了，从而主动放弃发起真实 HTTP 请求。
        }

        // 5. 无论是否命中物理挡板，都继续放行！
        // 如果命中了，去后置处理阶段；如果没命中，去真实外呼阶段。
        chain.doFilter();
    }
}