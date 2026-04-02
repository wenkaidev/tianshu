package com.tianshu.router.filters.route;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.invoker.IProtocolInvoker;
import com.tianshu.router.core.invoker.ProtocolInvokerFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.ConnectException;

/**
 * 🌟 天枢 - 物理外呼路由过滤器
 * 职责：根据物理接口的协议类型，动态选取 Invoker 发起真正的网络请求
 */
@Slf4j
@Component
public class ProtocolRouteFilter implements TianShuFilter {

    private final ProtocolInvokerFactory invokerFactory;

    public ProtocolRouteFilter(ProtocolInvokerFactory invokerFactory) {
        this.invokerFactory = invokerFactory;
    }

    @Override
    public int getOrder() {
        return 100; // 标志性排位：100。这是前置阶段与后置阶段的绝对分水岭。
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();

        // ==========================================
        // 🌟 协同防线：检查是否已被 Mock 或 Cache 截胡
        // ==========================================
        if (StringUtils.hasText(context.getPhysicalRespBody())) {
            log.debug("[Protocol Route] 检测到 physicalRespBody 已就绪 (Mock或缓存命中)，跳过真实外呼网络 I/O");
            chain.doFilter();
            return;
        }

        PhysicalApiConfig physicalApi = context.getPhysicalApiConfig();
        if (physicalApi == null) {
            context.markError(TianShuStatusEnum.ERROR.getCode(),"物理层路由配置丢失，无法发起外呼");
            return; // 强行打断
        }

        // ==========================================
        // 🌟 核心动作：获取对应协议的 Invoker 发起调用
        // ==========================================
        String protocol = physicalApi.getProtocolType(); // 如 "HTTP"
        long startTime = System.currentTimeMillis();

        try {
            // 1. 从工厂拿到针对当前协议的“武器”
            IProtocolInvoker invoker = invokerFactory.getInvoker(protocol);

            // 2. 发起真实网络请求 (这里会发生真正的网络阻塞或异步等待)
            String physicalRespBody = invoker.invoke(context);

            // 3. 将下游返回的真实报文存入上下文
            context.setPhysicalRespBody(physicalRespBody);

        } catch (ConnectException e) {
            // TCP 握手失败，或者底层拒绝连接。
            // 请求没有到达下游物理节点！(安全，可重试)
            context.setStatusCode("CONNECT_ERROR");
            context.setErrorMsg("无法连接到下游物理节点，请检查服务状态");
            log.error("[Protocol Route] ❌ 连接拒绝/超时! 耗时: {}ms", (System.currentTimeMillis() - startTime));
            return;

        } catch (java.net.SocketTimeoutException e) {
            // 精准捕获网络超时异常
            context.setStatusCode("TIMEOUT");
            context.setErrorMsg("外呼下游物理系统超时: " + physicalApi.getRequestUrl());
            log.error("[Protocol Route] ❌ 外呼超时! 耗时: {}ms", (System.currentTimeMillis() - startTime));
            return; // 网络都超时了，直接打断，不走后置脱敏策略了

        } catch (Exception e) {
            // 捕获其他网络/协议异常
            context.setStatusCode("ERROR");
            context.setErrorMsg("物理外呼异常: " + e.getMessage());
            log.error("[Protocol Route] ❌ 外呼发生未知异常", e);
            return; // 打断责任链

        } finally {
            // 4. 无论成功还是失败，精准记录纯网络 I/O 耗时
            context.setPhysicalCostTime(System.currentTimeMillis() - startTime);
        }

        // ==========================================
        // 🌟 带着下游的响应报文，进入后置处理阶段！
        // ==========================================
        chain.doFilter();
    }
}