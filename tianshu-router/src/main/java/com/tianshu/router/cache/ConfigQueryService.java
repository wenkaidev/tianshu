package com.tianshu.router.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.tianshu.common.model.LogicalApiConfig;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.common.model.RouteMappingConfig;
import com.tianshu.common.model.StrategyConfig;
import com.tianshu.dao.entity.LogicalApi;
import com.tianshu.dao.entity.PhysicalApi;
import com.tianshu.dao.entity.RouteMapping;
import com.tianshu.dao.entity.StrategyTemplate;
import com.tianshu.dao.mapper.LogicalApiMapper;
import com.tianshu.dao.mapper.PhysicalApiMapper;
import com.tianshu.dao.mapper.RouteMappingMapper;
import com.tianshu.dao.mapper.StrategyTemplateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 配置查询服务
 * 负责从数据库查询完整的配置信息并转换为缓存模型
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConfigQueryService {

    private final LogicalApiMapper logicalApiMapper;
    private final RouteMappingMapper routeMappingMapper;
    private final PhysicalApiMapper physicalApiMapper;
    private final StrategyTemplateMapper strategyTemplateMapper;
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取所有逻辑接口的完整配置（包含路由映射、策略、物理 API）
     * 用于 Router 模块初始化本地缓存
     * 
     * @return 完整的逻辑 API 配置列表
     */
    public List<LogicalApiConfig> getAllFullConfigs() {
        log.info("[配置查询] 开始查询全量逻辑 API 配置...");
        return getFullConfigsByApiCodes(null);
    }

    /**
     * 根据指定的 apiCode 列表获取完整配置
     * 用于增量更新场景
     * 
     * @param apiCodes 逻辑接口编码列表，为 null 时查询全部
     * @return 完整的逻辑 API 配置列表
     */
    public List<LogicalApiConfig> getFullConfigsByApiCodes(List<String> apiCodes) {
        if (apiCodes == null || apiCodes.isEmpty()) {
            log.info("[配置查询] 未指定 apiCode 列表，查询全部配置...");
            // 查询所有 LogicalApi
            List<LogicalApi> logicalApis = logicalApiMapper.selectAll();
            if (logicalApis == null || logicalApis.isEmpty()) {
                log.warn("[配置查询] 未查询到任何逻辑 API 配置");
                return Collections.emptyList();
            }
            log.info("[配置查询] 查询到 {} 个逻辑 API，开始组装完整配置...", logicalApis.size());
            
            // 为每个 LogicalApi 组装完整配置
            List<LogicalApiConfig> configs = logicalApis.stream()
                .map(this::assembleFullConfig)
                .collect(Collectors.toList());
            
            log.info("[配置查询] 配置组装完成，共 {} 个完整配置", configs.size());
            return configs;
        } else {
            log.info("[配置查询] 根据指定的 {} 个 apiCode 查询配置...", apiCodes.size());
            List<LogicalApiConfig> configs = new ArrayList<>();
            
            // 遍历每个 apiCode 进行查询
            for (String apiCode : apiCodes) {
                try {
                    // 先查询所有项目中的该 apiCode（因为可能跨项目）
                    List<LogicalApi> logicalApis = logicalApiMapper.selectByLogicalCode(apiCode);
                    if (logicalApis != null && !logicalApis.isEmpty()) {
                        for (LogicalApi api : logicalApis) {
                            LogicalApiConfig config = assembleFullConfig(api);
                            configs.add(config);
                            log.info("[配置查询] 已查询 apiCode: {} (projectCode: {})", 
                                apiCode, api.getProjectCode());
                        }
                    } else {
                        log.warn("[配置查询] 未找到 apiCode: {} 的配置", apiCode);
                    }
                } catch (Exception e) {
                    log.error("[配置查询] 查询 apiCode: {} 失败", apiCode, e);
                }
            }
            
            log.info("[配置查询] 增量查询完成，共 {} 个完整配置", configs.size());
            return configs;
        }
    }

    /**
     * 组装单个 LogicalApi 的完整配置
     */
    private LogicalApiConfig assembleFullConfig(LogicalApi api) {
        // 转换为 Config DTO
        LogicalApiConfig config = toLogicalApiConfig(api);
        
        // 查询该 LogicalApi 的所有路由映射
        List<RouteMapping> routeMappings = routeMappingMapper.selectByLogicalCode(
            api.getProjectCode(), api.getLogicalCode());
        
        if (routeMappings != null && !routeMappings.isEmpty()) {
            List<RouteMappingConfig> routeConfigs = routeMappings.stream()
                .map(this::assembleRouteMappingConfig)
                .collect(Collectors.toList());
            
            config.setRoutes(routeConfigs);
            log.debug("[配置组装] 逻辑 API {} 组装了 {} 个路由映射", 
                api.getLogicalCode(), routeConfigs.size());
        } else {
            config.setRoutes(new ArrayList<>());
            log.debug("[配置组装] 逻辑 API {} 没有路由映射", api.getLogicalCode());
        }
        
        return config;
    }

    /**
     * 组装路由映射配置（包含策略和物理 API）
     */
    private RouteMappingConfig assembleRouteMappingConfig(RouteMapping mapping) {
        RouteMappingConfig routeConfig = toRouteMappingConfig(mapping);
        
        // 解析并组装策略链
        assembleStrategies(routeConfig, mapping.getStrategyChainJson());
        
        // 查询并组装物理 API
        PhysicalApi physicalApi = physicalApiMapper.selectByProjectCodeAndPhysicalCode(
            mapping.getProjectCode(), mapping.getPhysicalCode());
        if (physicalApi != null) {
            routeConfig.setPhysicalApi(toPhysicalApiConfig(physicalApi));
            log.debug("[配置组装] 路由映射 {} 关联了物理 API {}", 
                mapping.getMappingCode(), physicalApi.getPhysicalCode());
        } else {
            log.warn("[配置组装] 路由映射 {} 未找到对应的物理 API: {}", 
                mapping.getMappingCode(), mapping.getPhysicalCode());
        }
        
        return routeConfig;
    }

    /**
     * 解析并组装策略链
     */
    private void assembleStrategies(RouteMappingConfig routeConfig, String strategyChainJson) {
        if (strategyChainJson == null || strategyChainJson.trim().isEmpty()) {
            routeConfig.setPreStrategies(new ArrayList<>());
            routeConfig.setPostStrategies(new ArrayList<>());
            return;
        }
        
        try {
            List<Map<String, Object>> chain = objectMapper.readValue(
                strategyChainJson, 
                new TypeReference<List<Map<String, Object>>>() {}
            );
            
            List<StrategyConfig> preStrategies = new ArrayList<>();
            List<StrategyConfig> postStrategies = new ArrayList<>();
            
            for (Map<String, Object> item : chain) {
                String strategyCode = (String) item.get("strategyCode");
                String type = (String) item.get("strategyType");
                
                if (strategyCode == null || type == null) {
                    continue;
                }
                
                // 根据 projectCode 和 strategyCode 查询策略模板
                StrategyTemplate template = strategyTemplateMapper.selectByProjectCodeAndStrategyCode(
                    routeConfig.getProjectCode(), strategyCode);
                
                if (template != null) {
                    StrategyConfig config = toStrategyConfig(template);
                    // 使用链中定义的类型（而不是模板中的类型）
                    config.setStrategyType(type);
                    
                    if ("PRE".equals(type)) {
                        preStrategies.add(config);
                    } else if ("POST".equals(type)) {
                        postStrategies.add(config);
                    }
                } else {
                    log.warn("[配置组装] 未找到策略模板：projectCode={}, strategyCode={}", 
                        routeConfig.getProjectCode(), strategyCode);
                }
            }
            
            routeConfig.setPreStrategies(preStrategies);
            routeConfig.setPostStrategies(postStrategies);
            
            log.debug("[配置组装] 路由映射 {} 组装了 {} 个前置策略，{} 个后置策略", 
                routeConfig.getMappingCode(), preStrategies.size(), postStrategies.size());
            
        } catch (Exception e) {
            log.error("[配置组装] 解析策略链 JSON 失败：{}", strategyChainJson, e);
            routeConfig.setPreStrategies(new ArrayList<>());
            routeConfig.setPostStrategies(new ArrayList<>());
        }
    }

    // ==================== Entity 转 Config 的转换方法 ====================

    /**
     * 将 LogicalApi Entity 转换为 LogicalApiConfig DTO
     */
    private LogicalApiConfig toLogicalApiConfig(LogicalApi entity) {
        if (entity == null) {
            return null;
        }

        LogicalApiConfig config = new LogicalApiConfig();
        config.setId(entity.getId());
        config.setProjectCode(entity.getProjectCode());
        config.setLogicalCode(entity.getLogicalCode());
        config.setApiName(entity.getApiName());
        config.setDescription(entity.getDescription());
        config.setIsAsync(entity.getIsAsync());
        config.setIsRetry(entity.getIsRetry());
        config.setMaxRetryCount(entity.getMaxRetryCount());
        config.setIsMock(entity.getIsMock());
        config.setMockResponse(entity.getMockResponse());
        config.setStatus(entity.getStatus());

        return config;
    }

    /**
     * 将 PhysicalApi Entity 转换为 PhysicalApiConfig DTO
     */
    private PhysicalApiConfig toPhysicalApiConfig(PhysicalApi entity) {
        if (entity == null) {
            return null;
        }

        PhysicalApiConfig config = new PhysicalApiConfig();
        config.setId(entity.getId());
        config.setProjectCode(entity.getProjectCode());
        config.setPhysicalCode(entity.getPhysicalCode());
        config.setApiName(entity.getApiName());
        config.setProtocolType(entity.getProtocolType());
        config.setRequestUrl(entity.getRequestUrl());
        config.setHttpContentType(entity.getHttpContentType());
        config.setConnectTimeoutMs(entity.getConnectTimeoutMs());
        config.setReadTimeoutMs(entity.getReadTimeoutMs());
        config.setTargetIp(entity.getTargetIp());
        config.setTargetPort(entity.getTargetPort());
        config.setTcpCharset(entity.getTcpCharset());
        config.setTcpLengthFieldLength(entity.getTcpLengthFieldLength());
        config.setTcpLengthCalcType(entity.getTcpLengthCalcType());
        config.setCustomClassName(entity.getCustomClassName());
        config.setRequestTemplate(entity.getRequestTemplate());
        config.setIsMock(entity.getIsMock());
        config.setMockResponse(entity.getMockResponse());

        return config;
    }

    /**
     * 将 StrategyTemplate Entity 转换为 StrategyConfig DTO
     */
    private StrategyConfig toStrategyConfig(StrategyTemplate entity) {
        if (entity == null) {
            return null;
        }

        StrategyConfig config = new StrategyConfig();
        config.setId(entity.getId());
        config.setProjectCode(entity.getProjectCode());
        config.setStrategyCode(entity.getStrategyCode());
        config.setStrategyName(entity.getStrategyName());
        config.setStrategyType(entity.getStrategyType());
        config.setScriptLanguage(entity.getScriptLanguage());
        config.setScriptContent(entity.getScriptContent());
        config.setParamSchemaJson(entity.getParamSchemaJson());
        config.setDescription(entity.getDescription());
        config.setStatus(entity.getStatus());

        return config;
    }

    /**
     * 将 RouteMapping Entity 转换为 RouteMappingConfig DTO
     */
    private RouteMappingConfig toRouteMappingConfig(RouteMapping entity) {
        if (entity == null) {
            return null;
        }

        RouteMappingConfig config = new RouteMappingConfig();
        config.setId(entity.getId());
        config.setProjectCode(entity.getProjectCode());
        config.setMappingCode(entity.getMappingCode());
        config.setMappingName(entity.getMappingName());
        config.setLogicalCode(entity.getLogicalCode());
        config.setPhysicalCode(entity.getPhysicalCode());
        config.setPriority(entity.getPriority());
        config.setRouteConditionScript(entity.getRouteConditionScript());
        config.setResponseTemplate(entity.getResponseTemplate());
        config.setStatus(entity.getStatus());

        return config;
    }
}
