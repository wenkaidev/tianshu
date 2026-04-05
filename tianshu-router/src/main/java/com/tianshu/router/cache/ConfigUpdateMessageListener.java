package com.tianshu.router.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tianshu.common.constant.RedisKeyConst;
import com.tianshu.common.model.LogicalApiConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

/**
 *  监听 Admin 发出的配置变更广播
 */
@Slf4j
@Component
public class ConfigUpdateMessageListener implements MessageListener {

    private final TianShuConfigCacheManager cacheManager;
    private final ConfigQueryService configQueryService;
    private final RedisMessageListenerContainer listenerContainer;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConfigUpdateMessageListener(
            TianShuConfigCacheManager cacheManager,
            ConfigQueryService configQueryService,
            RedisMessageListenerContainer listenerContainer) {
        this.cacheManager = cacheManager;
        this.configQueryService = configQueryService;
        this.listenerContainer = listenerContainer;
    }
    
    /**
     * 在 Bean 初始化完成后，注册监听器到容器
     */
    @PostConstruct
    public void registerListener() {
        log.info("[TianShu Cache] 正在注册配置变更监听器，频道: {}", RedisKeyConst.TOPIC_CONFIG_UPDATE);
        log.info("[TianShu Cache] 监听器容器状态: {}", listenerContainer.isRunning() ? "运行中" : "未运行");
        
        listenerContainer.addMessageListener(this, new PatternTopic(RedisKeyConst.TOPIC_CONFIG_UPDATE));
        
        log.info("[TianShu Cache] 配置变更监听器注册成功，开始监听频道: {}", RedisKeyConst.TOPIC_CONFIG_UPDATE);
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        log.info("[TianShu Cache] ========== onMessage 被调用 ==========");
        log.info("[TianShu Cache] 消息频道: {}", new String(message.getChannel()));
        log.info("[TianShu Cache] 消息模式: {}", pattern != null ? new String(pattern) : "null");
        
        String msgBody = new String(message.getBody());
        log.info("[TianShu Cache] 收到配置变更广播：{}", msgBody);
        
        try {
            // 1. 解析广播消息
            Map<String, Object> messageMap = objectMapper.readValue(
                msgBody, 
                new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}
            );
            
            String action = (String) messageMap.get("action");
            String apiCode = (String) messageMap.get("apiCode");
            Long timestamp = (Long) messageMap.get("timestamp");
            
            log.info("[TianShu Cache] 解析广播消息 - action: {}, apiCode: {}, timestamp: {}", 
                action, apiCode, timestamp);
            
            if ("UPDATE".equals(action) && apiCode != null && !apiCode.trim().isEmpty()) {
                // 2. 根据变更的 API Code，查询最新配置（优先从数据库查询）
                log.info("[TianShu Cache] 开始增量更新配置，apiCode: {}", apiCode);
                
                // 使用 ConfigQueryService 从数据库查询最新配置
                List<LogicalApiConfig> configs = configQueryService.getFullConfigsByApiCodes(
                    List.of(apiCode)
                );
                
                if (configs != null && !configs.isEmpty()) {
                    // 3. 刷新本地 JVM 内存！下一毫秒进来的请求就会使用新规则！
                    for (LogicalApiConfig config : configs) {
                        String logicalCode = config.getLogicalCode();
                        if (logicalCode != null) {
                            cacheManager.putLogicalApi(logicalCode, config);
                            log.info("[TianShu Cache] 配置已更新到本地缓存 - logicalCode: {}, projectCode: {}", 
                                logicalCode, config.getProjectCode());
                        }
                    }
                    
                    log.info("[TianShu Cache] 配置增量更新完成，更新了 {} 个配置", configs.size());
                } else {
                    log.warn("[TianShu Cache] 未查询到需要更新的配置，apiCode: {}", apiCode);
                }
            } else {
                log.warn("[TianShu Cache] 收到不支持的广播类型，action: {}", action);
            }
            
        } catch (Exception e) {
            log.error("[TianShu Cache] 处理配置变更广播失败：{}", e.getMessage(), e);
            // 不抛出异常，避免影响其他消息处理
        }
    }
}
