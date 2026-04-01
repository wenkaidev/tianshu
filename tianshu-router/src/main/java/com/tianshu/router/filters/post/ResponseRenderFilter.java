package com.tianshu.router.filters.post;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 响应渲染过滤器
 * Order = 120: 渲染出最终返回的 JSON
 */
@Component
public class ResponseRenderFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 120;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现响应渲染逻辑
        chain.doFilter();
    }
}
