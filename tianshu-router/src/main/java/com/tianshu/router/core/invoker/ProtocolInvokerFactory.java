package com.tianshu.router.core.invoker;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 🌟 天枢 - 协议执行器工厂
 */
@Component
public class ProtocolInvokerFactory {

    private final Map<String, IProtocolInvoker> invokerMap = new ConcurrentHashMap<>();

    // Spring 会自动将所有实现了 IProtocolInvoker 的 Bean 注入到这个 List 中
    public ProtocolInvokerFactory(List<IProtocolInvoker> invokers) {
        for (IProtocolInvoker invoker : invokers) {
            invokerMap.put(invoker.supportProtocol().toUpperCase(), invoker);
        }
    }

    public IProtocolInvoker getInvoker(String protocolType) {
        IProtocolInvoker invoker = invokerMap.get(protocolType.toUpperCase());
        if (invoker == null) {
            throw new UnsupportedOperationException("网关暂不支持该外呼协议: " + protocolType);
        }
        return invoker;
    }
}