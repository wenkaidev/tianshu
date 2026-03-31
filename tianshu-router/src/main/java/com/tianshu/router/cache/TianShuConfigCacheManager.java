package com.tianshu.router.cache;

import com.tianshu.common.model.LogicalApiConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢JVM内存缓存
 * 存储完整的 LogicalApiConfig（包含嵌套的 RouteMappingConfig、StrategyConfig、PhysicalApiConfig）
 */
@Slf4j
@Component
public class TianShuConfigCacheManager {

    // 核心缓存池：Key 是 logicalCode，Value 是组装好的庞大配置对象
    private final Map<String, LogicalApiConfig> logicalApiCache = new ConcurrentHashMap<>();
    

    /**
     * 供 Filter 调用的 O(1) 极速查询方法
     * @param apiCode 逻辑接口 CODE
     * @return 完整的配置对象，如果不存在则返回 null
     */
    public LogicalApiConfig getLogicalApi(String apiCode) {
        LogicalApiConfig config = logicalApiCache.get(apiCode);
        if (config != null) {
            log.debug("[缓存命中] 获取逻辑 API 配置：{}", apiCode);
        } else {
            log.debug("[缓存未命中] 获取逻辑 API 配置：{}", apiCode);
        }
        return config;
    }

    /**
     * 供后台更新时调用的覆盖方法
     * @param apiCode 逻辑接口 CODE
     * @param config 完整的配置对象
     */
    public void putLogicalApi(String apiCode, LogicalApiConfig config) {
        logicalApiCache.put(apiCode, config);
        log.info("[缓存更新] 更新逻辑 API 配置：{}", apiCode);
    }
    
    /**
     * 删除指定的配置
     * @param apiCode 逻辑接口 CODE
     */
    public void removeLogicalApi(String apiCode) {
        logicalApiCache.remove(apiCode);
        log.info("[缓存删除] 删除逻辑 API 配置：{}", apiCode);
    }
    
    /**
     * 清空所有缓存
     */
    public void clearAll() {
        logicalApiCache.clear();
        log.info("[缓存清空] 已清空所有缓存配置");
    }
    
    /**
     * 获取缓存统计信息
     * @return 缓存中的配置数量
     */
    public int getCacheSize() {
        return logicalApiCache.size();
    }
}
