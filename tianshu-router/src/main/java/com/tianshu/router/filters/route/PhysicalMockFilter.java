package com.tianshu.router.filters.route;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 物理挡板过滤器
 * Order = 50: 物理接口 Mock 拦截
 */
@Component
public class PhysicalMockFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 50;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现物理挡板 Mock 逻辑
        chain.doFilter();
    }
}
