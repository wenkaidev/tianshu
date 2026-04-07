package com.tianshu.router.config;

import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRule;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRuleManager;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.List;

/**
 * 天枢 - Sentinel 本地配置文件加载器
 * 作用：从 application.yml 中读取规则，并初始化到 Sentinel 内存中
 */
@Data
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "tianshu.sentinel")
public class SentinelLocalRuleConfig {

    // 变量名必须与 yml 中的 degrade-rules 对应 (Spring自动处理烤肉串转驼峰)
    private List<DegradeRule> degradeRules;

    @PostConstruct
    public void initRules() {
        if (degradeRules != null && !degradeRules.isEmpty()) {

            // 核心逻辑：将解析好的规则集合，一次性加载到 Sentinel 内存管理器中
            DegradeRuleManager.loadRules(degradeRules);

            log.info("[Sentinel Local] 成功从 application.yml 加载了 {} 条物理接口熔断规则！", degradeRules.size());
        } else {
            log.info("[Sentinel Local] 暂未在 application.yml 中配置任何熔断规则。");
        }
    }
}