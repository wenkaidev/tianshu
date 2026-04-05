package com.tianshu.router.filters.post;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.common.model.StrategyConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.utils.XmlMapConverter;
import lombok.extern.slf4j.Slf4j;
import com.tianshu.common.utils.GroovySandboxUtil;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 🌟 天枢网关 - 后置策略过滤器 (金融级防篡改 & 多协议适配版)
 */
@Slf4j
@Component
public class PostStrategyFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 110;
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        RouteMappingConfig routeMapping = context.getRouteMappingConfig();

        if (routeMapping == null || routeMapping.getPostStrategies() == null || routeMapping.getPostStrategies().isEmpty()) {
            chain.doFilter();
            return;
        }

        List<StrategyConfig> postStrategies = routeMapping.getPostStrategies();
        // 这是下游真实的返回
        String physicalRespBody = context.getPhysicalRespBody();
        Map<String, Object> respDataMap = new HashMap<>();

        // ==========================================
        // 动作 1：智能报文探测与统一 Map 转化 (JSON & XML 抹平)
        // ==========================================
        if (StringUtils.hasText(physicalRespBody)) {
            String trimmedBody = physicalRespBody.trim();
            try {
                if (trimmedBody.startsWith("{") || trimmedBody.startsWith("[")) {
                    // 处理 JSON
                    respDataMap = JSON.parseObject(trimmedBody, new TypeReference<Map<String, Object>>(){});
                } else if (XmlMapConverter.isXmlContent(trimmedBody)) {
                    // 处理 XML（支持带长度前缀的报文，如：0150<xml>...</xml>）
                    String xmlContent = XmlMapConverter.extractXmlContent(trimmedBody);
                    respDataMap = XmlMapConverter.xmlToMap(xmlContent);
                } else {
                    // 处理纯文本或其他异构格式（作为一个特殊字段塞进去，让脚本也能兜底处理）
                    respDataMap.put("rawText", trimmedBody);
                }
            } catch (Exception e) {
                log.warn("[PostStrategy] 解析下游响应报文失败, 报文前缀: {}",
                        trimmedBody.substring(0, Math.min(20, trimmedBody.length())));
            }
        }

        // ==========================================
        // 动作 2：构建双向沙箱环境
        // ==========================================
        Map<String, Object> scriptEnv = new HashMap<>();
        // 无论下游是 XML 还是 JSON，在这里都被抹平为了 Map，脚本编写者心智负担为 0！
        scriptEnv.put("respData", respDataMap);
        scriptEnv.put("reqData", context.getBusinessData());
        scriptEnv.put("tianshuStatus", context.getStatusCode());

        // ==========================================
        // 动作 3：执行脱敏与清洗逻辑
        // ==========================================
        for (StrategyConfig strategy : postStrategies) {
            try {
                GroovySandboxUtil.execute(strategy.getScriptContent(), scriptEnv);
            } catch (Exception e) {
                context.markError(TianShuStatusEnum.ERROR.getCode(),"后置策略致命错误");
                log.error("[PostStrategy] 强杀请求！后置策略报错: {}", strategy.getStrategyName(), e);
                return;
            }
        }

        // ==========================================
        // 动作 4：保存清洗成果
        // ==========================================
        if (!respDataMap.isEmpty()) {
            // 将被脚本清洗好的数据，安全地放进系统扩展池！
            // 它是为了给最后一关 ResponseRenderFilter 做 FreeMarker 模板渲染用的。
            context.getSystemExtMap().put("cleanedRespMap", respDataMap);
        }

        chain.doFilter();
    }
}