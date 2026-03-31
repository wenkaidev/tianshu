package com.tianshu.router.core.chain;

/**
 * 🌟 天枢网关 - 过滤器责任链游标接口
 */
public interface TianShuFilterChain {

    /**
     * 推进责任链到下一个过滤器。
     * 内部通过 TianShuContextHolder 获取当前请求上下文。
     */
    void doFilter();

}