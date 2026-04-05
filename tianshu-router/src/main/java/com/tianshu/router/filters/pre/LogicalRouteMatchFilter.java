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

import java.util.Map;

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
        return 10;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // 实现逻辑路由查找逻辑
        TianShuContext context = TianShuContextHolder.getContext();
        
        // 1. 从 Header 中提取 API Code（兼容大小写）
        Map<String, String> headers = context.getRequestHeaders();
        String apiCode = headers.get("X-Api-Code");
        if (apiCode == null) {
            apiCode = headers.get("x-api-code"); // Tomcat 会转为小写
        }
        if (apiCode == null) {
            apiCode = headers.get("X-API-CODE"); // 其他容器可能保持大写
        }
        
        if (apiCode == null || apiCode.trim().isEmpty()) {
            log.warn("[Logical Route Match Filter] 缺少必需的请求头 X-Api-Code");
            context.markError(TianShuStatusEnum.ERROR.getCode(), "Missing required header: X-Api-Code");
            return; // 中断责任链
        }
        context.setLogicalApiCode(apiCode);

        // 2. 从缓存 O(1) 拿出只读的逻辑接口配置胖对象
        LogicalApiConfig logicalApi = cacheManager.getLogicalApi(apiCode);
        if (logicalApi == null) {
            log.warn("[Logical Route Match Filter] 未找到逻辑接口配置, apiCode: {}", apiCode);
            context.markError(TianShuStatusEnum.ROUTE_MISS.getCode(), "Logical API not found: " + apiCode);
            return; // 中断责任链
        }

        // 3. 执行脚本，匹配出唯一的路由规则 (RouteMappingConfig)
        RouteMappingConfig matchedRoute = null;
        try {
            matchedRoute = routeMatcher.match(logicalApi.getRoutes(), context);
        } catch (Exception e) {
            // 匹配失败，记录日志并返回
            log.warn("[Logical Route Match Filter] 逻辑接口匹配失败, 逻辑接口: {}, 错误信息: {}", apiCode, e.getMessage());
            context.markError(TianShuStatusEnum.ROUTE_MISS.getCode(), TianShuStatusEnum.ROUTE_MISS.getDesc());
            return; // 中断责任链
        }
        
        // 4. 如果没匹配到路由规则
        if (matchedRoute == null) {
            log.warn("[Logical Route Match Filter] 未匹配到任何路由规则, apiCode: {}", apiCode);
            context.markError(TianShuStatusEnum.ROUTE_MISS.getCode(), "No matching route found for apiCode: " + apiCode);
            return; // 中断责任链
        }

        // 5. 指针赋值！零 GC负担！
        context.setLogicalApiConfig(logicalApi);
        context.setRouteMappingConfig(matchedRoute);
        context.setPhysicalApiConfig(matchedRoute.getPhysicalApi());

        chain.doFilter();
    }
}
