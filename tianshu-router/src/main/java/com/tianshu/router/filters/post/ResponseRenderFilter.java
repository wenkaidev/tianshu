package com.tianshu.router.filters.post;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.utils.FreeMarkerRenderUtil;
import com.tianshu.router.core.utils.XmlMapConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 天枢 - 后置响应报文渲染过滤器
 * 职责：结合 LogicalApi的响应模板与清洗后的数据，生成平台最终响应报文 (platformRespBody)
 */
@Slf4j
@Component
public class ResponseRenderFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 120; // 必须排在后置策略 (110) 之后，是责任链的最后一环
    }

    @Override
    @SuppressWarnings("unchecked")
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        RouteMappingConfig routeMappingConfig = context.getRouteMappingConfig();

        // 防呆校验：如果连逻辑配置都没拿到，直接把下游原始报文扔出去兜底
        if (routeMappingConfig == null) {
            context.setPlatformRespBody(context.getPhysicalRespBody());
            chain.doFilter();
            return;
        }

        try {
            String responseTemplate = routeMappingConfig.getResponseTemplate();

            // 1. 获取被清洗过的数据大脑 (优先从上一关的扩展池里拿)
            Map<String, Object> finalDataModel = new HashMap<>();
            Object cleanedMapObj = context.getSystemExtMap().get("cleanedRespMap");

            if (cleanedMapObj instanceof Map) {
                finalDataModel = (Map<String, Object>) cleanedMapObj;
            } else {
                // 如果没有配置后置策略，扩展池里没数据，我们就现场把 physicalRespBody 临时解析一下
                String physicalResp = context.getPhysicalRespBody();
                if (StringUtils.hasText(physicalResp)) {
                    String trimmedResp = physicalResp.trim();
                    if (trimmedResp.startsWith("{") || trimmedResp.startsWith("[")) {
                        // 处理 JSON 格式
                        finalDataModel = JSON.parseObject(trimmedResp, new TypeReference<Map<String, Object>>(){});
                    } else if (XmlMapConverter.isXmlContent(trimmedResp)) {
                        // 处理 XML 格式（支持带长度前缀的报文，如：0150<xml>...</xml>）
                        try {
                            String xmlContent = XmlMapConverter.extractXmlContent(trimmedResp);
                            finalDataModel = XmlMapConverter.xmlToMap(xmlContent);
                        } catch (Exception e) {
                            log.warn("[Response Render] XML 解析失败，降级为纯文本处理: {}", e.getMessage());
                            finalDataModel.put("raw_response", physicalResp);
                        }
                    } else {
                        // 应对极端的纯文本返回
                        finalDataModel.put("raw_response", physicalResp);
                    }
                }
            }

            // ==========================================
            // 分支 A：开启了 FreeMarker 响应模板渲染
            // ==========================================
            if (StringUtils.hasText(responseTemplate)) {
                log.debug("[Response Render] 触发 FreeMarker 响应模板渲染");

                // 将数据喂给极致性能的 FreeMarker 引擎
                String renderedBody = FreeMarkerRenderUtil.render(responseTemplate, finalDataModel);

                // 存入最终响应字段！
                context.setPlatformRespBody(renderedBody);
            }
            // ==========================================
            // 分支 B：智能兜底透传
            // ==========================================
            else {
                log.debug("[Response Render] 未配置响应模板，执行兜底透传");

                if (cleanedMapObj instanceof Map) {
                    // 如果数据被后置策略洗过，但没配模板，必须重新序列化为 JSON 返回
                    context.setPlatformRespBody(JSON.toJSONString(finalDataModel));
                } else {
                    // 最极致的零损耗：没被洗过，也没配模板，直接把下游原始报文一字不落地透传给前端！
                    context.setPlatformRespBody(context.getPhysicalRespBody());
                }
            }

        } catch (Exception e) {
            log.error("[Response Render] 响应报文渲染致命错误, ApiCode: {}", context.getLogicalApiCode(), e);
            // 强制将状态标为 ERROR，最外层的 Controller/whenComplete 会捕获这个状态，
            context.markError(TianShuStatusEnum.ERROR.getCode(),"天枢组装响应报文异常: " + e.getMessage());
        }

        // 完美通关，责任链执行结束！
        chain.doFilter();
    }
}