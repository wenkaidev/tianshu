package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * 全局日志初始化过滤器
 * Order = 10: 初始化 TraceId 与时间
 */
@Component
public class GlobalLogInitFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 10;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现日志初始化逻辑
        chain.doFilter();
    }
}
