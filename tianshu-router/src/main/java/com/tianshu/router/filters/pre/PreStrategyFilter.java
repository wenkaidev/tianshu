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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 🌟 天枢 - 前置策略过滤器 (纯粹的脚本执行引擎)
 * 职责：遍历并执行挂载的 Groovy 前置脚本，直接对 BusinessData 内存进行读写修改
 */
@Slf4j
@Component
public class PreStrategyFilter implements TianShuFilter {

    @Override
    public int getOrder() {
        return 30; // 在报文解析 (Order=28) 之后执行
    }

    @Override
    public void doFilter(TianShuFilterChain chain) {
        TianShuContext context = TianShuContextHolder.getContext();
        RouteMappingConfig routeMapping = context.getRouteMappingConfig();

        // 1. 极速获取提前组装好的只读策略列表
        List<StrategyConfig> preStrategies = routeMapping.getPreStrategies();

        // 2. 如果没有挂载任何前置策略，直接放行，零性能损耗
        if (preStrategies == null || preStrategies.isEmpty()) {
            chain.doFilter();
            return;
        }

        // ==========================================
        // 🌟 核心动作：构建 Groovy 沙箱的执行环境
        // ==========================================
        Map<String, Object> scriptEnv = new HashMap<>();

        // 💡 直接把上一关 (PayloadParseFilter) 已经解析好并塞满数据的 BusinessData 的内存引用传进去！
        // 脚本里的任何 data.put() 都会直接修改这块内存。
        scriptEnv.put("data", context.getBusinessData());

        // 顺便暴露 Header，方便脚本做类似 headers.get("token") 的鉴权校验
        scriptEnv.put("headers", context.getRequestHeaders());

        // ==========================================
        // 🌟 依次执行前置策略脚本
        // ==========================================
        for (StrategyConfig strategy : preStrategies) {
            try {
                log.debug("[PreStrategy] 开始执行前置脚本: {}", strategy.getStrategyName());

                // 丢进沙箱执行。不接收返回值，因为数据已经通过引用被原地篡改了！
                GroovySandboxUtil.execute(strategy.getScriptContent(), scriptEnv);

            } catch (Exception e) {
                context.markError(TianShuStatusEnum.ERROR.getCode(),"前置策略 [" + strategy.getStrategyName() + "] 执行失败: " + e.getMessage());
                return; // 中断责任链
            }
        }

        // 3. 脚本全部通关，放行！此时 context 里的 BusinessData 已经被洗得干干净净、服服帖帖了。
        chain.doFilter();
    }
}