package com.tianshu.router.core.invoker;

import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.net.SocketTimeoutException;

/**
 * 🌟 天枢 - 物理调用协议抽象基类 (模板方法模式)
 * 职责：统一处理外呼前置校验、超时获取、日志打印、底层异常拦截与翻译
 */
@Slf4j
public abstract class AbstractProtocolInvoker implements IProtocolInvoker {

    /**
     * ⚡️ 模板方法：被 ProtocolRouteFilter 直接调用。
     * 加 final 修饰，禁止子类重写这个执行骨架！
     */
    @Override
    public final String invoke(TianShuContext context) throws Exception {
        PhysicalApiConfig physicalApi = context.getPhysicalApiConfig();

        // 1. 统一提取超时时间（如果没有配置，给一个默认的 3000ms 兜底，防止把网关线程卡死）
        int timeout = physicalApi.getConnectTimeoutMs() != null && physicalApi.getConnectTimeoutMs() > 0
                ? physicalApi.getConnectTimeoutMs()
                : 3000;

        String targetUrl = physicalApi.getRequestUrl();
        String reqBody = context.getPhysicalReqBody();

        // 1. 🌟 优化：利用多态，打印各自协议特有的目标描述
        String targetInfo = formatTargetInfo(physicalApi);
        log.info("[Protocol Route]🚀开始发起物理外呼, 协议: {}, 目标: {}", supportProtocol(), targetInfo);
        if (log.isTraceEnabled()) {
            log.trace("[Protocol Invoker] 发送报文内容:\n{}", reqBody);
        }

        try {
            // 2. 🌟 核心：调用子类具体实现的物理外呼逻辑
            String respBody = doInvoke(context, physicalApi, reqBody, timeout);

            // 3. 统一处理成功响应后的日志
            if (log.isTraceEnabled()) {
                log.trace("[Protocol Invoker] 收到底层响应报文:\n{}", respBody);
            }
            return respBody;

        } catch (SocketTimeoutException e) {
            // 4. 统一的异常翻译 (将底层的网络超时，翻译成网关可读的错误)
            log.error("[Protocol Invoker] 网络外呼超时! 目标: {}", targetUrl);
            throw e; // 继续向上抛，由 ProtocolRouteFilter 去处理并设置 context.setStatusCode("TIMEOUT")

        } catch (Exception e) {
            // 5. 统一的未知异常拦截
            log.error("[Protocol Invoker] 网络外呼发生异常! 目标: {}", targetUrl, e);
            throw new RuntimeException("底层网络请求失败: " + e.getMessage(), e);
        }
    }

    /**
     * 钩子方法：留给具体的协议实现类 (如 Http, Dubbo) 去实现真正的 I/O 逻辑
     * * @param context   网关上下文 (里面有 Headers 等)
     * @param physicalApi 物理接口配置
     * @param reqBody   已经渲染好的请求体
     * @param timeout   经过统一处理的安全超时时间
     * @return 下游返回的原始字符串
     */
    protected abstract String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception;
}