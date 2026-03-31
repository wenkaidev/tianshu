package com.tianshu.router.loader;

import com.tianshu.common.model.LogicalApiConfig;
import com.tianshu.router.cache.ConfigQueryService;
import com.tianshu.router.cache.TianShuConfigCacheManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 天枢配置全量加载器
 * 在天枢启动时自动执行，从数据库加载全量配置到本地缓存
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigFullLoader implements ApplicationRunner {

    private final ConfigQueryService configQueryService;
    private final TianShuConfigCacheManager cacheManager;

    @Override
    public void run(ApplicationArguments args) {
        log.info("========================================");
        log.info("    开始加载全量天枢配置...");
        log.info("========================================");
        
        try {
            // 1. 从数据库查询全量配置
            List<LogicalApiConfig> allConfigs = configQueryService.getAllFullConfigs();
            
            if (allConfigs == null || allConfigs.isEmpty()) {
                log.warn("[全量加载] 未查询到任何配置数据");
            } else {
                // 2. 批量加载到本地缓存
                for (LogicalApiConfig config : allConfigs) {
                    String logicalCode = config.getLogicalCode();
                    cacheManager.putLogicalApi(logicalCode, config);
                }
                
                log.info("[全量加载] 成功加载 {} 个逻辑 API 配置", allConfigs.size());
            }
            
            // 3. 打印缓存统计信息
            log.info("[全量加载] 当前缓存大小：{}", cacheManager.getCacheSize());
            
            log.info("========================================");
            log.info("    全量配置加载完成！");
            log.info("========================================");
            
        } catch (Exception e) {
            log.error("[全量加载] 加载配置失败：{}", e.getMessage(), e);
            throw new RuntimeException("全量配置加载失败", e);
        }
    }
}
