package com.tianshu.router.filters.pre;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 🌟 天枢 - 报文解析过滤器
 * 职责：在所有轻量级校验通过后，将原始 String 报文解析为 Map，塞入 BusinessData 供后续脚本使用
 */
@Slf4j
@Component
public class PayloadParseFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 28; // 精准卡位：在鉴权/挡板之后，前置策略(30)之前
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        String originalReqBody = context.getPlatformReqBody();

        // 只有当报文不为空，且看起来像 JSON 时，才去消耗 CPU 解析
        if (StringUtils.hasText(originalReqBody) && originalReqBody.trim().startsWith("{")) {
            try {
                // 转换为 Map
                Map<String, Object> payloadMap = JSON.parseObject(
                        originalReqBody,
                        new TypeReference<Map<String, Object>>(){}
                );

                // 把数据全部放进 BusinessData！
                // 后面的 PreStrategyFilter、RouteMatcher、RequestRenderFilter 都可以直接用了
                context.getBusinessData().putAll(payloadMap);

            } catch (Exception e) {
                log.warn("[Payload Parse] 报文解析为 Map 失败: {}", e.getMessage());
                context.markError(TianShuStatusEnum.ERROR.getCode(),"报文解析为Map失败");
                return; // 中断责任链
            }
        }

        chain.doFilter();
    }
}