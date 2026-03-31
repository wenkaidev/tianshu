package com.tianshu.router.cache;

import com.tianshu.common.model.LogicalApiConfig;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/**
 * 配置查询服务测试
 */
@Slf4j
@SpringBootTest
public class ConfigQueryServiceTest {

    @Autowired
    private ConfigQueryService configQueryService;

    @Test
    public void testGetAllFullConfigs() {
        log.info("===== 开始测试全量配置查询 =====");
        
        // 执行查询
        List<LogicalApiConfig> configs = configQueryService.getAllFullConfigs();
        
        // 输出结果
        log.info("查询到 {} 个完整配置", configs.size());
        
        if (!configs.isEmpty()) {
            LogicalApiConfig firstConfig = configs.get(0);
            log.info("第一个配置信息:");
            log.info("  - logicalCode: {}", firstConfig.getLogicalCode());
            log.info("  - apiName: {}", firstConfig.getApiName());
            log.info("  - routes 数量：{}", firstConfig.getRoutes() != null ? firstConfig.getRoutes().size() : 0);
            
            if (firstConfig.getRoutes() != null && !firstConfig.getRoutes().isEmpty()) {
                var firstRoute = firstConfig.getRoutes().get(0);
                log.info("  - 第一个路由映射：{}", firstRoute.getMappingName());
                log.info("    - physicalCode: {}", firstRoute.getPhysicalApi() != null ? 
                    firstRoute.getPhysicalApi().getPhysicalCode() : "null");
                log.info("    - preStrategies 数量：{}", firstRoute.getPreStrategies() != null ? 
                    firstRoute.getPreStrategies().size() : 0);
                log.info("    - postStrategies 数量：{}", firstRoute.getPostStrategies() != null ? 
                    firstRoute.getPostStrategies().size() : 0);
            }
        }
        
        log.info("===== 测试完成 =====");
    }
}
