package com.tianshu.router.core.invoker.impl;

import com.alibaba.nacos.api.naming.pojo.Instance;
import com.tianshu.common.enums.ProtocolTypeEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.discovery.DynamicNacosManager;
import com.tianshu.router.core.invoker.AbstractProtocolInvoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 🌟 天枢 - 终极微服务跨集群联邦执行器
 */
@Slf4j
@Component
public class OpenFeignProtocolInvoker extends AbstractProtocolInvoker {

    // Spring Cloud 本地集群寻址
    private final LoadBalancerClient loadBalancerClient;
    // 天枢自研：跨集群动态寻址引擎
    private final DynamicNacosManager dynamicNacosManager;
    // HTTP 外呼复用组件
    private final HttpProtocolInvoker httpProtocolInvoker;

    public OpenFeignProtocolInvoker(LoadBalancerClient loadBalancerClient,
                                    DynamicNacosManager dynamicNacosManager,
                                    HttpProtocolInvoker httpProtocolInvoker) {
        this.loadBalancerClient = loadBalancerClient;
        this.dynamicNacosManager = dynamicNacosManager;
        this.httpProtocolInvoker = httpProtocolInvoker;
    }

    @Override
    public String supportProtocol() {
        return ProtocolTypeEnum.OPENFEIGN.getCode();
    }

    @Override
    public String formatTargetInfo(PhysicalApiConfig physicalApi) {
        if (StringUtils.hasText(physicalApi.getRegistryUrl())) {
            return "Remote Nacos [" + physicalApi.getRegistryUrl() + "] Service [" + physicalApi.getServiceName() + "]";
        }
        return "Local Cluster Service [" + physicalApi.getServiceName() + "]";
    }

    @Override
    protected String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception {

        String serviceName = physicalApi.getServiceName();
        if (!StringUtils.hasText(serviceName)) {
            throw new IllegalArgumentException("未配置 service_name");
        }

        String targetIp;
        int targetPort;
        String registryUrl = physicalApi.getRegistryUrl();

        // ==========================================
        // 核心分流：本地集群 VS 跨集群联邦寻址
        // ==========================================
        if (StringUtils.hasText(registryUrl)) {

            // 🚀 分支 A：用户在页面配置了独立的 Nacos！使用天枢原生动态管理器！
            log.debug("[Service Discovery] 触发跨集群隔离寻址: {}", registryUrl);
            Instance nativeInstance = dynamicNacosManager.getHealthyInstance(
                    registryUrl,
                    physicalApi.getNacosNamespace(),
                    physicalApi.getNacosGroup(),
                    serviceName
            );

            if (nativeInstance == null) {
                throw new RuntimeException("独立注册中心无可用服务实例: " + serviceName);
            }
            targetIp = nativeInstance.getIp();
            targetPort = nativeInstance.getPort();

        } else {

            // 🚀 分支 B：传统模式，复用网关自身所在的 Nacos 环境
            log.debug("[Service Discovery] 触发本地同集群寻址");
            ServiceInstance springInstance = loadBalancerClient.choose(serviceName);

            if (springInstance == null) {
                throw new RuntimeException("本地注册中心找不到在线服务: " + serviceName);
            }
            targetIp = springInstance.getHost();
            targetPort = springInstance.getPort();
        }

        // ==========================================
        // 组装物理 URL 并复用 Http 执行器
        // ==========================================
        String actualPhysicalUrl = String.format("http://%s:%s%s", targetIp, targetPort, physicalApi.getServicePath());

        log.info("[Service Discovery] 最终路由物理目标: {}", actualPhysicalUrl);

        // 克隆配置，移花接木
        PhysicalApiConfig tempConfig = new PhysicalApiConfig();

        BeanUtils.copyProperties(physicalApi, tempConfig);
        tempConfig.setRequestUrl(actualPhysicalUrl);

        context.setPhysicalApiConfig(tempConfig);

        return httpProtocolInvoker.doInvoke(context, tempConfig, reqBody, timeout);
    }
}