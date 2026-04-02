package com.tianshu.router.core.utils;

import freemarker.template.Configuration;
import freemarker.template.Template;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.DigestUtils;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢 - 高性能 FreeMarker 渲染引擎
 */
@Slf4j
public class FreeMarkerRenderUtil {

    // 1. 全局唯一的 FreeMarker 配置实例 (线程安全，极其耗费资源，只准实例化一次！)
    private static final Configuration FREEMARKER_CFG;

    // 2. 核心缓存池：缓存编译好的 Template 对象
    // Key: 模板字符串的 MD5
    // Value: 编译后的 FreeMarker Template 对象
    private static final Map<String, Template> TEMPLATE_CACHE = new ConcurrentHashMap<>();

    static {
        FREEMARKER_CFG = new Configuration(Configuration.VERSION_2_3_32);
        FREEMARKER_CFG.setDefaultEncoding("UTF-8");
        // ⚠️ 极其关键的一步：关闭数字的千分位格式化！
        // 否则你的订单号 12345678 会被渲染成 12,345,678，发给下游直接报错！
        FREEMARKER_CFG.setNumberFormat("computer");
        FREEMARKER_CFG.setLogTemplateExceptions(false); // 交给业务层打日志
    }

    /**
     * ⚡️ 极速渲染方法
     * @param templateStr 数据库里配的模板字符串，如 {"userId": "${userId}", "amt": ${amount}}
     * @param dataModel 提供给模板的数据模型 (通常就是 BusinessData)
     * @return 渲染后的最终报文
     */
    public static String render(String templateStr, Map<String, Object> dataModel) {
        if (templateStr == null || templateStr.trim().isEmpty()) {
            return "";
        }

        try {
            // 1. 获取编译好的 Template (使用 MD5 保证缓存精准匹配，哪怕模板改了一个空格也能感知)
            String md5Key = DigestUtils.md5DigestAsHex(templateStr.getBytes("UTF-8"));

            Template template = TEMPLATE_CACHE.computeIfAbsent(md5Key, key -> {
                log.info("[FreeMarker Engine] 首次编译新模板, MD5: {}", key);
                try {
                    // 将字符串编译为真正的 Template 对象，这个过程很慢，但只执行一次！
                    return new Template(key, new StringReader(templateStr), FREEMARKER_CFG);
                } catch (Exception e) {
                    throw new RuntimeException("模板编译失败", e);
                }
            });

            // 2. 将数据模型塞入模板，输出结果
            try (StringWriter writer = new StringWriter()) {
                // FreeMarker 原生支持将 Map 直接作为数据模型根节点
                template.process(dataModel, writer);
                return writer.toString();
            }

        } catch (Exception e) {
            log.error("[FreeMarker Engine] 模板渲染失败! 模板内容: {}, 数据: {}", templateStr, dataModel, e);
            throw new RuntimeException("报文渲染异常: " + e.getMessage());
        }
    }
}