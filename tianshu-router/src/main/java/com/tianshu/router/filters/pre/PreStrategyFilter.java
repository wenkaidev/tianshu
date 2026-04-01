package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 前置策略过滤器
 * Order = 30: 执行 Groovy 前置安全/清洗脚本
 */
@Component
public class PreStrategyFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 30;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现 Groovy 前置脚本执行逻辑
        chain.doFilter();
    }
}
