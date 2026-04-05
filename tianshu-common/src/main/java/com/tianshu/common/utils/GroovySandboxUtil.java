package com.tianshu.common.utils;

import groovy.lang.Binding;
import groovy.lang.GroovyClassLoader;
import groovy.lang.Script;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.SecureASTCustomizer;
import org.springframework.util.DigestUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 🌟 天枢 - 极其严格的 Groovy 动态脚本安全沙箱
 */
@Slf4j
public class GroovySandboxUtil {

    // 1. 核心缓存池：缓存的是编译后的 Class 对象，而非 Script 实例！(防止 Metaspace OOM)
    // Key: 脚本内容的 MD5 散列值
    // Value: 编译好的 Groovy Class
    private static final Map<String, Class<? extends Script>> SCRIPT_CLASS_CACHE = new ConcurrentHashMap<>();

    // 2. 线程安全的类加载器 (全局复用)
    private static final GroovyClassLoader GROOVY_CLASS_LOADER;

    static {
        // 🚀 初始化阶段：构建坚不可摧的“安全结界”
        CompilerConfiguration config = new CompilerConfiguration();
        SecureASTCustomizer secureASTCustomizer = new SecureASTCustomizer();

        // 禁用所有包导入 (除了基本类型和我们需要的数据结构)
        secureASTCustomizer.setImportsWhitelist(Arrays.asList(
                "java.util.HashMap", "java.util.ArrayList", "java.util.Map", "java.util.List",
                "java.lang.String", "java.lang.Integer", "java.lang.Long",
                "java.lang.Boolean", "java.lang.Double","org.apache.commons.codec.digest.DigestUtils"
        ));

        // 彻底封死 import java.lang.System / Runtime / Class / Thread
        secureASTCustomizer.setStarImportsWhitelist(Arrays.asList("java.util.*"));

        // 禁用危险的系统级方法和反射调用
        secureASTCustomizer.setReceiversBlackList(Arrays.asList(
                System.class.getName(),
                Runtime.class.getName(),
                Thread.class.getName(),
                Class.class.getName()
        ));

        //  禁用闭包创建 (防止黑客通过复杂的闭包绕过沙箱)
        secureASTCustomizer.setClosuresAllowed(false);
        // 禁用自定义方法定义 (脚本只能是一段纯粹的执行逻辑，不能自己声明 def xxx())
        secureASTCustomizer.setMethodDefinitionAllowed(false);

        // 将安全策略注入编译器
        config.addCompilationCustomizers(secureASTCustomizer);
        GROOVY_CLASS_LOADER = new GroovyClassLoader(GroovySandboxUtil.class.getClassLoader(), config);
    }

    /**
     *  核心执行方法：编译并运行脚本，获取返回值
     */
    public static Object execute(String scriptText, Map<String, Object> envVariables) {
        if (scriptText == null || scriptText.trim().isEmpty()) {
            return null;
        }

        try {
            // 1. 获取安全的脚本 Class (利用 MD5 缓存，实现纳秒级复用)
            Class<? extends Script> scriptClass = getCompiledClass(scriptText);

            // 2. 极其重要：每次执行必须 new 一个新的 Script 实例！
            // 因为 Binding (变量绑定) 是线程不安全的，如果并发请求共用一个 Script 实例，会导致数据串场！
            Script scriptInstance = scriptClass.getDeclaredConstructor().newInstance();

            // 3. 注入当前请求的上下文变量
            Binding binding = new Binding();
            if (envVariables != null) {
                for (Map.Entry<String, Object> entry : envVariables.entrySet()) {
                    binding.setVariable(entry.getKey(), entry.getValue());
                }
            }
            scriptInstance.setBinding(binding);

            // 4. 在沙箱中执行脚本，并返回结果
            return scriptInstance.run();

        } catch (Exception e) {
            log.error("[Groovy Sandbox] 脚本执行异常. 脚本内容:\n{}\n变量:{}", scriptText, envVariables, e);
            throw new RuntimeException("动态脚本执行失败: " + e.getMessage());
        }
    }

    /**
     * 缓存驱动的极速编译器
     */
    private static Class<? extends Script> getCompiledClass(String scriptText) {
        // 使用 MD5 作为缓存 Key，因为脚本内容可能很长，直接做 Key 会消耗大量堆内存
        String scriptMd5 = DigestUtils.md5DigestAsHex(scriptText.getBytes());

        // 经典的 ConcurrentHashMap 缓存获取模式 (并发安全)
        return SCRIPT_CLASS_CACHE.computeIfAbsent(scriptMd5, key -> {
            log.info("[Groovy Sandbox] 首次遇到新脚本，触发底层编译: {}", scriptMd5);
            // 真正的编译动作，耗时极高，但每个脚本生命周期内只执行一次！
            return GROOVY_CLASS_LOADER.parseClass(scriptText);
        });
    }
}