package com.tianshu.router.filters.pre;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.common.model.StrategyConfig;
import com.tianshu.common.utils.GroovySandboxUtil;
import com.tianshu.router.core.chain.TianShuFilter;
import com.tianshu.router.core.chain.TianShuFilterChain;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 前置策略过滤器
 * Order = 30: 执行 Groovy 前置脚本
 */
@Slf4j
@Component
public class PreStrategyFilter implements TianShuFilter {
    
    @Override
    public int getOrder() {
        return 30;
    }
    
    @Override
    public void doFilter(TianShuFilterChain chain) {
        // 实现 Groovy 前置脚本执行逻辑
        TianShuContext context = TianShuContextHolder.getContext();

        // 1. O(1) 极速拿到刚才缓存里组装好的当前路由配置
        RouteMappingConfig routeMapping = context.getRouteMappingConfig();

        // 2. 重点：直接拿提前准备好的前置策略 List，没有数据库，没有 JSON 解析！
        List<StrategyConfig> preStrategies = routeMapping.getPreStrategies();

        // 3. 判空防呆
        if (preStrategies != null && !preStrategies.isEmpty()) {

            // 4. 依次执行 Groovy 脚本
            for (StrategyConfig strategy : preStrategies) {
                try {
                    // 调用 Groovy 沙箱执行真正的代码
                    GroovySandboxUtil.execute(strategy.getScriptContent(), context.getBusinessData());
                } catch (Exception e) {
                    context.markError(TianShuStatusEnum.ERROR.getCode(),"策略执行失败: " + strategy.getStrategyName());
                    return; // 中断责任链
                }
            }
        }

        // 顺利执行完所有前置策略，进入下一个 Filter
        chain.doFilter();
    }
}
