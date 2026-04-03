package com.tianshu.router.core.invoker.impl;

import com.tianshu.common.enums.ProtocolTypeEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.invoker.AbstractProtocolInvoker;
import com.tianshu.router.core.invoker.custom.ICustomProtocolPlugin;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢 - 自定义协议外呼执行器 (万能插件引擎)
 * 核心特性：支持 Spring Bean 动态寻址、非 Spring 类动态实例化、方法级反射缓存
 */
@Slf4j
@Component
public class CustomProtocolInvoker extends AbstractProtocolInvoker implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    // 反射性能核武器：缓存解析好的 Method 对象，避免每次调用都去遍历类的方法表
    // Key: "全类名#方法名"
    private final Map<String, Method> methodCache = new ConcurrentHashMap<>();

    // 缓存实例化好的非 Spring 对象
    private final Map<String, ICustomProtocolPlugin> instanceCache = new ConcurrentHashMap<>();

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Override
    public String supportProtocol() {
        return ProtocolTypeEnum.CUSTOM.getCode();
    }

    @Override
    public String formatTargetInfo(PhysicalApiConfig physicalApi) {
        return "CustomPlugin [" + physicalApi.getCustomClassName() + "#"
                + (StringUtils.hasText("") ? "" : "execute") + "]";
    }

    @Override
    protected String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception {

        // 假设数据库扩展字段存在这两个属性
        String className = physicalApi.getCustomClassName();
        String methodName = ""; // 暂不支持

        if (!StringUtils.hasText(className)) {
            throw new IllegalArgumentException("协议类型为 CUSTOM，但未配置 custom_className");
        }

        // ==========================================
        //  1：加载目标类并获取实例 (Spring 优先)
        // ==========================================
        ICustomProtocolPlugin pluginInstance = getPluginInstance(className);

        // ==========================================
        // 2：决定调用哪个方法
        // ==========================================
        try {
            if (!StringUtils.hasText(methodName) || "execute".equals(methodName)) {
                // 如果没有指定特殊方法名，直接调用接口定义的默认方法，享受极致的原生调用性能！
                return pluginInstance.execute(context, reqBody, timeout);
            }

            // ==========================================
            // 3：通过反射调用用户指定的自定义方法
            // ==========================================
            String cacheKey = className + "#" + methodName;

            // 利用 computeIfAbsent 实现线程安全的缓存获取与加载
            Method targetMethod = methodCache.computeIfAbsent(cacheKey, key -> {
                try {
                    Class<?> clazz = pluginInstance.getClass();
                    // 严格约定：自定义方法必须和接口方法保持同样的入参签名！
                    Method m = clazz.getMethod(methodName, TianShuContext.class, String.class, int.class);
                    // 取消 Java 语言访问检查，进一步压榨反射性能
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException e) {
                    throw new RuntimeException("在自定义类中找不到合法的方法: " + methodName +
                            " (请确保入参为 TianShuContext, String, int)", e);
                }
            });

            // 执行反射调用
            Object result = targetMethod.invoke(pluginInstance, context, reqBody, timeout);
            return result == null ? "" : String.valueOf(result);

        } catch (InvocationTargetException e) {
            // ⚠️ 致命避坑：反射调用的方法如果抛出异常，会被包装成 InvocationTargetException。
            // 必须把包裹的真实异常（比如 SocketTimeoutException）扒出来再往上抛，
            // 否则父类 AbstractProtocolInvoker 将无法正确捕获并翻译状态码！
            Throwable realException = e.getTargetException();
            if (realException instanceof Exception) {
                throw (Exception) realException;
            }
            throw e;
        }
    }

    /**
     * 智能实例获取器
     */
    private ICustomProtocolPlugin getPluginInstance(String className) throws Exception {
        // 优先从本地缓存中找（主要针对非 Spring 管理的类）
        if (instanceCache.containsKey(className)) {
            return instanceCache.get(className);
        }

        Class<?> clazz = Class.forName(className);

        // 强校验：必须实现我们的安全契约接口
        if (!ICustomProtocolPlugin.class.isAssignableFrom(clazz)) {
            throw new ClassCastException("类 " + className + " 必须实现 ICustomProtocolPlugin 接口！");
        }

        try {
            // 尝试从 Spring 容器里拿。如果这个自定义类加了 @Service 或 @Component，这里就能拿到！
            ICustomProtocolPlugin springBean = (ICustomProtocolPlugin) applicationContext.getBean(clazz);
            log.debug("[Custom Protocol] 成功从 Spring 容器获取插件实例: {}", className);
            return springBean;
        } catch (BeansException e) {
            // 没关系，它可能只是一个普通的 Java 类
            log.debug("[Custom Protocol] 类 {} 不是 Spring Bean，将执行反射实例化", className);

            // 调用无参构造函数进行实例化
            ICustomProtocolPlugin newInstance = (ICustomProtocolPlugin) clazz.getDeclaredConstructor().newInstance();

            // 存入缓存，实现单例复用，防止 OOM
            instanceCache.put(className, newInstance);
            return newInstance;
        }
    }
}