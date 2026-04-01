package com.tianshu.router.filters.route;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 协议路由过滤器
 * Order = 100: 枢纽！调用 InvokerFactory 发起网络外呼
 */
@Component
public class ProtocolRouteFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 100;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现协议调用核心逻辑
        chain.doFilter();
    }
}
