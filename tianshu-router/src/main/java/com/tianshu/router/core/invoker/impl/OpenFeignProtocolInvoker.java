package com.tianshu.router.core.invoker.impl;

import com.tianshu.common.enums.ProtocolTypeEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.invoker.AbstractProtocolInvoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 🌟 天枢网关 - 微服务发现协议执行器 (替代动态 OpenFeign 的最佳实践)
 * 核心特性：结合 Nacos/Eureka 进行服务发现，利用 LoadBalancer 客户端侧负载均衡
 */
@Slf4j
@Component
public class OpenFeignProtocolInvoker extends AbstractProtocolInvoker {

    private final LoadBalancerClient loadBalancerClient;
    private final HttpProtocolInvoker httpProtocolInvoker;

    // 注入 Spring Cloud 的负载均衡器和我们写好的 HTTP 执行器
    public OpenFeignProtocolInvoker(LoadBalancerClient loadBalancerClient,
                                           HttpProtocolInvoker httpProtocolInvoker) {
        this.loadBalancerClient = loadBalancerClient;
        this.httpProtocolInvoker = httpProtocolInvoker;
    }

    @Override
    public String supportProtocol() {
        return ProtocolTypeEnum.OPENFEIGN.getCode();
    }

    @Override
    public String formatTargetInfo(PhysicalApiConfig physicalApi) {
        return "Service [" + physicalApi.getServiceName() + "] Path [" + physicalApi.getServicePath() + "]";
    }

    @Override
    protected String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception {

        String serviceName = physicalApi.getServiceName();
        String servicePath = physicalApi.getServicePath();

        if (!StringUtils.hasText(serviceName)) {
            throw new IllegalArgumentException("协议为微服务调用，但未配置 service_name");
        }

        // ==========================================
        // 🌟 核心动作 1：去注册中心 (Nacos) 动态寻址并负载均衡
        // ==========================================
        // 这行代码底层会执行轮询 (RoundRobin) 或权重路由，挑出一台健康的机器
        ServiceInstance instance = loadBalancerClient.choose(serviceName);

        if (instance == null) {
            log.error("[Service Discovery] 寻址失败! 注册中心找不到在线服务: {}", serviceName);
            // 抛出异常，外层的 ProtocolRouteFilter 会捕获并返回 502 Bad Gateway
            throw new RuntimeException("服务离线或未注册: " + serviceName);
        }

        // ==========================================
        // 🌟 核心动作 2：组装真实的物理 URL
        // ==========================================
        // 例如组装出：http://192.168.1.100:8081/api/v1/users
        String actualPhysicalUrl = String.format("http://%s:%s%s",
                instance.getHost(), instance.getPort(), servicePath);

        log.debug("[Service Discovery] 动态寻址成功! {} -> {}", serviceName, actualPhysicalUrl);

        // ==========================================
        // 🌟 核心动作 3：巧妙的“移花接木”
        // ==========================================
        // 为了复用 HttpProtocolInvoker，我们临时克隆一个配置，把真实 URL 塞进去
        PhysicalApiConfig tempConfig = new PhysicalApiConfig();
        // ... (省略其他属性的 copy，实际可用 BeanUtils)
        tempConfig.setPhysicalUrl(actualPhysicalUrl);
        tempConfig.setTimeout(physicalApi.getTimeout());

        // 强行把 context 里的配置替换为带有真实 URL 的配置
        context.setPhysicalApiConfig(tempConfig);

        // 💥 直接调用现成的 HTTP 执行器发起真实的 OkHttp 请求！绝对的 DRY (Don't Repeat Yourself) 原则！
        return httpProtocolInvoker.doInvoke(context, tempConfig, reqBody, timeout);
    }
}