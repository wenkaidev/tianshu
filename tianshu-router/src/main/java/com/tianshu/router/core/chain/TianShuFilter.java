package com.tianshu.router.core.chain;

import org.springframework.core.Ordered;

/**
 * 天枢 - 核心过滤器标准接口
 * 所有业务组件都必须实现此接口
 */
public interface TianShuFilter extends Ordered {

    /**
     * 执行过滤逻辑
     * 
     * @param chain 责任链游标。
     *              如果当前 Filter 处理正常，必须调用 chain.doFilter() 将请求传递下去；
     *              如果需要拦截（如命中挡板、限流报错），则不要调用 chain.doFilter()，直接 return 中断。
     */
    void doFilter(TianShuFilterChain chain);

    /**
     * 获取执行顺序（继承自 Spring 的 Ordered 接口）
     * 
     * @return 顺序值，数字越小，优先级越高，越先被执行
     */
    @Override
    int getOrder();
}
