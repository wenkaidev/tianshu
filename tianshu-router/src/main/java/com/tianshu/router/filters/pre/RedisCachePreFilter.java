package com.tianshu.router.filters.pre;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * Redis 前置缓存过滤器
 * Order = 45: 查 Redis。命中则直接打断责任链！
 */
@Component
public class RedisCachePreFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 45;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现 Redis 缓存查询和短路逻辑
        chain.doFilter();
    }
}
