package com.tianshu.router.filters.pre;

import com.alibaba.fastjson.JSON;
import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.utils.FreeMarkerRenderUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 天枢 - 外呼报文组装过滤器
 * 职责：结合 PhysicalApiConfig 的模板与 BusinessData，生成最终发给下游的 physicalReqBody
 */
@Slf4j
@Component
public class RequestRenderFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 40; // 在前置策略 (30) 将数据洗完之后执行
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        PhysicalApiConfig physicalApi = context.getPhysicalApiConfig();

        // 拿到已经被 PreStrategyFilter 魔改过的最新数据池
        Map<String, Object> businessData = context.getBusinessData();

        try {
            String requestTemplate = physicalApi.getRequestTemplate();

            // ==========================================
            // 🌟 分支 A：开启了 FreeMarker 模板渲染
            // ==========================================
            if (requestTemplate != null && !requestTemplate.trim().isEmpty()) {
                log.debug("[Request Render] 触发 FreeMarker 模板渲染");

                // 将 BusinessData 喂给模板引擎
                String renderedBody = FreeMarkerRenderUtil.render(requestTemplate, businessData);

                // 存入 Context，这就是马上要发给下游的真实报文！
                context.setPhysicalReqBody(renderedBody);
            }
            // ==========================================
            // 🌟 分支 B：智能兜底 (没有配置模板，直接全量透传)
            // ==========================================
            else {
                log.debug("[Request Render] 未配置模板，执行 JSON 序列化兜底");

                if (!businessData.isEmpty()) {
                    // 如果数据池里有数据（前面被解析成了 Map），说明可能被脚本改过，必须重新序列化为 JSON
                    context.setPhysicalReqBody(JSON.toJSONString(businessData));
                } else {
                    // 如果连 Map 都没有（比如完全没配策略），直接把最原始的报文透传给下游，做到零损耗
                    context.setPhysicalReqBody(context.getPlatformReqBody());
                }
            }

            // 完美通关，前往真正的外呼枢纽！
            chain.doFilter();

        } catch (Exception e) {
            // 渲染报错（比如模板里写了 ${amount}，但前端压根没传这个字段，导致 FreeMarker 报 Null）
            context.markError(TianShuStatusEnum.ERROR.getCode(),"组装发往下游的报文失败: " + e.getMessage());
            log.error("[Request Render] 报文渲染致命错误, ApiCode: {}", context.getLogicalApiConfig().getLogicalCode(), e);

            // 中断责任链，这烂摊子绝对不能发给下游！
            return;
        }
    }
}