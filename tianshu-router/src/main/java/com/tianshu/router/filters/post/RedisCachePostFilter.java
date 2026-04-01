package com.tianshu.router.filters.post;

import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import org.springframework.stereotype.Component;

/**
 * Redis 后置缓存过滤器
 * Order = 130: 如果接口开启了缓存，将最终 JSON 写入 Redis
 */
@Component
public class RedisCachePostFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 130;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // TODO: 实现 Redis 缓存写入逻辑
        chain.doFilter();
    }
}
