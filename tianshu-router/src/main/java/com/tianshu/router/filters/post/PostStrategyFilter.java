package com.tianshu.router.filters.post;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 后置策略过滤器
 * Order = 110: 执行 Groovy 后置提取脚本
 */
@Component
public class PostStrategyFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 110;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现 Groovy 后置脚本执行逻辑
        chain.doFilter();
    }
}
