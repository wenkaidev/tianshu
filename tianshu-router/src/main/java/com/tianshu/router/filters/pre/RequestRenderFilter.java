package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 请求渲染过滤器
 * Order = 40: 组装好请求参数
 */
@Component
public class RequestRenderFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 40;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现请求参数组装逻辑
        chain.doFilter();
    }
}
