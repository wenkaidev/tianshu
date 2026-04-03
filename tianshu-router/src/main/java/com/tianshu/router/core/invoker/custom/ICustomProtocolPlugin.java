package com.tianshu.router.core.invoker.custom;

import com.tianshu.router.core.context.TianShuContext;

/**
 * 天枢 - 自定义协议插件契约接口
 * 任何需要在 CustomProtocolInvoker 中被调用的自定义类，必须实现本接口。
 */
public interface ICustomProtocolPlugin {

    /**
     * 默认的执行方法。
     * 如果数据库中没有配置 custom_method_name，则默认调用此方法。
     * * @param context 网关上下文
     * @param reqBody 已经渲染好的请求报文
     * @param timeout 超时时间(毫秒)
     * @return 下游返回的原始响应字符串
     */
    default String execute(TianShuContext context, String reqBody, int timeout) throws Exception {
        throw new UnsupportedOperationException("未实现默认的 execute 方法，且未在配置中指定自定义方法名");
    }
}