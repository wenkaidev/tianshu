package com.tianshu.router.core.utils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 基于 ${} 的报文模板极速渲染器
 * 支持嵌套属性访问和默认值
 */
public class TemplateRenderUtil {
    
    private static final Pattern TEMPLATE_PATTERN = Pattern.compile("\\$\\{([^}]+)}");
    
    /**
     * 渲染模板
     * @param template 模板字符串，如：${user.name}
     * @param data 数据上下文
     * @return 渲染后的字符串
     */
    public static String render(String template, Map<String, Object> data) {
        if (template == null || template.isEmpty()) {
            return template;
        }
        
        Matcher matcher = TEMPLATE_PATTERN.matcher(template);
        StringBuffer sb = new StringBuffer();
        
        while (matcher.find()) {
            String expression = matcher.group(1);
            String value = resolveExpression(expression, data);
            matcher.appendReplacement(sb, value != null ? value : "");
        }
        matcher.appendTail(sb);
        
        return sb.toString();
    }
    
    /**
     * 解析表达式（支持嵌套和默认值）
     * 支持格式：${user.name}、${user.name:default}
     */
    private static String resolveExpression(String expression, Map<String, Object> data) {
        // 检查是否有默认值
        int defaultIndex = expression.lastIndexOf(':');
        String defaultValue = null;
        
        if (defaultIndex > 0) {
            defaultValue = expression.substring(defaultIndex + 1);
            expression = expression.substring(0, defaultIndex);
        }
        
        // 解析嵌套属性
        String[] parts = expression.split("\\.");
        Object current = data;
        
        for (String part : parts) {
            if (current == null) {
                return defaultValue;
            }
            
            if (current instanceof Map) {
                current = ((Map<?, ?>) current).get(part);
            } else {
                return defaultValue;
            }
        }
        
        return current != null ? current.toString() : defaultValue;
    }
    
    /**
     * 快速渲染（无默认值场景）
     */
    public static String renderSimple(String template, Map<String, String> data) {
        String result = template;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            result = result.replace("${" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }
}
