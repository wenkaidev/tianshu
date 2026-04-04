package com.tianshu.router.config;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Redis 消息监听配置
 * 专门用于处理 Redis Pub/Sub 订阅
 */
@Slf4j
@Configuration
public class RedisMessageListenerConfig {
    
    /**
     * 配置 Redis 消息监听器容器
     * 使用 Lettuce 连接工厂，避免与 Redisson 冲突
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory) {
        
        log.info("[Redis Config] 正在初始化 Redis 消息监听器容器...");
        
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        
        log.info("[Redis Config] Redis 消息监听器容器初始化完成");
        
        return container;
    }
}
