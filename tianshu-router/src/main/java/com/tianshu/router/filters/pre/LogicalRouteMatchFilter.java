package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;

/**
 * 逻辑路由匹配过滤器
 * Order = 20: 基于内存缓存进行 O(1) 路由寻址
 */
public class LogicalRouteMatchFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 20;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现逻辑路由查找逻辑
        chain.doFilter();
    }
}
