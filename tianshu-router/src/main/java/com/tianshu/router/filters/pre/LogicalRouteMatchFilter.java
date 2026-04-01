package com.tianshu.router.filters.pre;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.LogicalApiConfig;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.router.cache.TianShuConfigCacheManager;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.match.RouteMatcher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 逻辑路由匹配过滤器
 * Order = 20: 基于内存缓存进行 O(1) 路由寻址
 */
@Slf4j
@Component
public class LogicalRouteMatchFilter implements TianShuFilter {

    @Autowired
    private TianShuConfigCacheManager cacheManager;
    @Autowired
    private RouteMatcher routeMatcher;

    @Override
    public int getOrder() {
        return 20;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // 实现逻辑路由查找逻辑
        TianShuContext context = TianShuContextHolder.getContext();
        String apiCode = context.getRequestHeaders().get("X-Api-Code");

        // 1. 从缓存 O(1) 拿出只读的逻辑接口配置胖对象
        LogicalApiConfig logicalApi = cacheManager.getLogicalApi(apiCode);

        // 2. 执行脚本，匹配出唯一的路由规则 (RouteMappingConfig)
        RouteMappingConfig matchedRoute = null;
        try {
            matchedRoute = routeMatcher.match(logicalApi.getRoutes(), context);
        } catch (Exception e) {
            // 匹配失败，记录日志并返回
            log.warn("[Logical Route Match Filter] 逻辑接口匹配失败, 逻辑接口: {}, 错误信息: {}", apiCode, e.getMessage());
            context.markError(TianShuStatusEnum.ROUTE_MISS.getCode(),TianShuStatusEnum.ROUTE_MISS.getDescription());
            return; // 中断责任链
        }

        // 3. 巅峰性能：仅仅是指针赋值！零 GC 负担！
        context.setLogicalApiConfig(logicalApi);
        context.setRouteMappingConfig(matchedRoute);
        context.setPhysicalApiConfig(matchedRoute.getPhysicalApi());

        chain.doFilter();
    }
}
