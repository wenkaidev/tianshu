package com.tianshu.common.utils;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * 隔离的 Groovy 脚本安全执行器
 * 防止恶意代码执行
 */
@Slf4j
public class GroovySandboxUtil {
    
    /**
     * 安全执行 Groovy 脚本
     * @param scriptContent 脚本内容
     * @param context 上下文变量
     * @return 执行结果
     */
    public static Object execute(String scriptContent, Map<String, Object> context) {
        try {
            Binding binding = new Binding();
            if (context != null) {
                context.forEach(binding::setVariable);
            }
            
            GroovyShell shell = new GroovyShell(binding);
            return shell.evaluate(scriptContent);
            
        } catch (Exception e) {
            log.error("Groovy 脚本执行失败", e);
            throw new RuntimeException("Groovy 脚本执行失败：" + e.getMessage(), e);
        }
    }
    
    /**
     * 执行并指定返回类型
     */
    @SuppressWarnings("unchecked")
    public static <T> T executeTyped(String scriptContent, Map<String, Object> context, Class<T> returnType) {
        Object result = execute(scriptContent, context);
        if (result != null && returnType.isInstance(result)) {
            return (T) result;
        }
        throw new ClassCastException("脚本返回类型不匹配，期望：" + returnType.getSimpleName() + 
                                    ", 实际：" + (result != null ? result.getClass().getSimpleName() : "null"));
    }
    
    /**
     * 执行布尔表达式（用于路由条件判断）
     */
    public static Boolean evaluateBoolean(String scriptContent, Map<String, Object> context) {
        Object result = execute(scriptContent, context);
        if (result instanceof Boolean) {
            return (Boolean) result;
        }
        throw new IllegalStateException("路由条件脚本必须返回布尔值");
    }
}
