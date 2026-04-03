package com.tianshu.router.core.discovery;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.pojo.Instance;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢网关 - 动态 Nacos 客户端多租户管理器
 * 职责：根据页面配置的异地/隔离 Nacos 地址，动态创建并缓存底层的 NamingService
 */
@Slf4j
@Component
public class DynamicNacosManager {

    // 核心缓存：复用 Nacos 底层的 gRPC/HTTP 长连接
    // Key: registryUrl + "@" + namespace
    private final Map<String, NamingService> namingServiceCache = new ConcurrentHashMap<>();

    /**
     * 获取健康的下游实例 (自带 Nacos 原生负载均衡策略)
     */
    public Instance getHealthyInstance(String registryUrl, String namespace, String group, String serviceName) throws Exception {

        String safeNamespace = namespace == null ? "" : namespace;
        String safeGroup = group == null ? "DEFAULT_GROUP" : group;
        String cacheKey = registryUrl + "@" + safeNamespace;

        // 1. 获取或动态创建该专属注册中心的客户端
        NamingService namingService = namingServiceCache.computeIfAbsent(cacheKey, key -> {
            try {
                log.info("[Dynamic Nacos] 发现全新跨集群注册中心，正在建立底层长连接: {}", key);
                Properties properties = new Properties();
                properties.setProperty(PropertyKeyConst.SERVER_ADDR, registryUrl);
                if (!safeNamespace.isEmpty()) {
                    properties.setProperty(PropertyKeyConst.NAMESPACE, safeNamespace);
                }
                // 如果目标 Nacos 有密码，这里也可以动态塞入 USERNAME 和 PASSWORD

                // 调用原生 SDK 创建寻址服务
                return NacosFactory.createNamingService(properties);
            } catch (Exception e) {
                log.error("[Dynamic Nacos] 建立注册中心连接失败: {}", registryUrl, e);
                throw new RuntimeException("无法连接到独立注册中心: " + registryUrl, e);
            }
        });

        // 2.直接利用 Nacos 原生 SDK 选取一台健康机器！
        // selectOneHealthyInstance 内部会自动利用 Nacos 的本地服务列表缓存，并且会执行轮询/权重等负载均衡算法
        return namingService.selectOneHealthyInstance(serviceName, safeGroup);
    }
}