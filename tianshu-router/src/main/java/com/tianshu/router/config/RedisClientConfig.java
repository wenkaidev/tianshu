package com.tianshu.router.config;

import com.tianshu.common.constant.RedisKeyConst;
import com.tianshu.router.cache.ConfigUpdateMessageListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Redis 客户端/连接池配置
 * 如 Redisson
 */
@Configuration
public class RedisClientConfig {
    
    /**
     * 配置 Redis 消息监听器容器
     * 用于监听 Admin 发出的配置变更广播
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            ConfigUpdateMessageListener configUpdateMessageListener) {
        
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        
        // 订阅配置更新频道
        container.addMessageListener(configUpdateMessageListener, 
            new PatternTopic(RedisKeyConst.TOPIC_CONFIG_UPDATE));
        
        return container;
    }
}
