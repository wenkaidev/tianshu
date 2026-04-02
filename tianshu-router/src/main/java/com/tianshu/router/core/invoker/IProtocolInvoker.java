package com.tianshu.router.core.invoker;

import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;

/**
 * 🌟 天枢 - 物理调用协议执行器接口
 */
public interface IProtocolInvoker {

    /**
     * 该执行器支持的协议类型 (如 "HTTP", "DUBBO", "TCP")
     */
    String supportProtocol();

    /**
     * 发起真正的网络调用，并返回下游原始响应报文
     */
    String invoke(TianShuContext context) throws Exception;

    // 让各个协议自己决定怎么打印目标地址
    String formatTargetInfo(PhysicalApiConfig physicalApi);
}