package com.tianshu.router.core.match;


import com.alibaba.fastjson.JSON;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.common.utils.GroovySandboxUtil;
import com.tianshu.router.core.context.TianShuContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 🌟 天枢网关 - 动态路由匹配引擎
 */
@Slf4j
@Component
public class RouteMatcher {

    /**
     * 核心匹配逻辑：遍历路由列表，执行条件脚本，返回第一个命中的路由
     */
    public RouteMappingConfig match(List<RouteMappingConfig> routes, TianShuContext context) {

        // 防呆校验：如果在 Admin 后台配置了接口，但没挂载任何路由规则，直接抛错
        if (routes == null || routes.isEmpty()) {
            throw new RuntimeException("该逻辑接口未配置任何底层物理路由规则");
        }

        // 1. 准备 Groovy 脚本的执行上下文 (将网关请求数据暴露给脚本)
        Map<String, Object> scriptEnv = buildScriptEnvironment(context);

        // 2. 按优先级遍历路由 (注意：routes 在存入缓存前，必须已经按 priority 升序排好！)
        for (RouteMappingConfig route : routes) {
            String script = route.getRouteConditionScript();

            // 🌟 场景 A：无条件路由 (通常作为兜底路由，优先级设为最低，比如 99)
            if (!StringUtils.hasText(script)) {
                log.debug("[Route Matcher] 命中无条件兜底路由: {}", route.getMappingCode());
                return route;
            }

            // 🌟 场景 B：执行 Groovy 脚本进行动态条件判断
            try {
                // 调用沙箱执行脚本，期望脚本最后返回一个 boolean 值
                Object result = GroovySandboxUtil.execute(script, scriptEnv);

                if (result instanceof Boolean && (Boolean) result) {
                    log.debug("[Route Matcher] 动态路由脚本匹配成功, 命中路由: {}", route.getMappingCode());
                    return route;
                }
            } catch (Exception e) {
                // 脚本执行报错，说明当前请求不满足该路由条件或报文格式有误，记录日志并继续匹配下一条
                log.warn("[Route Matcher] 路由脚本执行异常, RouteId: {}, 原因: {}", route.getMappingCode(), e.getMessage());
            }
        }

        // 3. 所有路由都没命中
        throw new RuntimeException("请求未命中任何路由规则");
    }

    /**
     * 极其关键的一步：将 TianShuContext 转化为 Groovy 脚本能轻松调用的 Map 变量
     */
    private Map<String, Object> buildScriptEnvironment(TianShuContext context) {
        Map<String, Object> env = new HashMap<>();

        // 1. 暴露请求头
        env.put("headers", context.getRequestHeaders() != null ? context.getRequestHeaders() : new HashMap<>());

        // 2. 暴露 HTTP 方法和路径
        env.put("method", context.getRequestMethod());
        env.put("path", context.getRequestPath());

        // 3. 🔥 进阶优化：将 String 报文解析为 Map，脚本可直接拿 data.amount
        String platformReqBody = context.getPlatformReqBody();
        Map<String, Object> bodyMap = new HashMap<>();

        // 只有当报文不为空且不为空白字符串时才解析
        if (StringUtils.hasText(platformReqBody)) {
            try {
                // 核心：将 JSON 字符串解析为 Map
                bodyMap = JSON.parseObject(platformReqBody);
            } catch (Exception e) {
                log.warn("[Route Env Builder] 解析请求报文为 JSON 失败，将使用空Map，报文: {}", platformReqBody, e);
                // 解析失败时返回空Map，避免脚本报空指针异常
                bodyMap = new HashMap<>();
            }
        }

        // 把解析好的 Map 放入环境变量，变量名叫 data
        env.put("data", bodyMap);

        // 保留原来的 bodyStr 供需要字符串的场景使用
        env.put("bodyStr", platformReqBody);

        return env;
    }
}