package com.tianshu.router.core.chain;

import java.util.List;

/**
 * 默认的责任链游标调度实现
 * 
 * 核心原理：
 * 1. 维护一个已排序的 Filter 列表
 * 2. 通过 index 游标控制执行顺序
 * 3. 每次 doFilter() 调用执行下一个 Filter
 * 4. Filter 可以选择继续传递或中断责任链
 */
public class DefaultTianShuFilterChain implements TianShuFilterChain {


    private final List<TianShuFilter> filters;
    
    /**
     * 当前执行到的过滤器游标索引
     */
    private int index = 0;

    /**
     * 构造函数
     * 
     * @param filters 已排序的过滤器列表
     */
    public DefaultTianShuFilterChain(List<TianShuFilter> filters) {
        this.filters = filters;
    }

    /**
     * 执行责任链
     * 如果游标还没有走到尽头，就取出下一个 Filter 执行
     */
    @Override
    public void doFilter() {
        // 如果游标还没有走到尽头，就取出下一个 Filter 执行
        if (this.index < filters.size()) {
            TianShuFilter filter = filters.get(this.index++);
            // 将执行权交给具体的 Filter，同时把 chain 自己也传进去，方便 Filter 继续推进
            filter.doFilter(this);
        }
    }
}
