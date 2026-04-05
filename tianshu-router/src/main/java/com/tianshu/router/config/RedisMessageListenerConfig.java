package com.tianshu.router.config;

import io.lettuce.core.RedisURI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.time.Duration;

/**
 * Redis 消息监听配置
 * 专门用于处理 Redis Pub/Sub 订阅
 * 注意：必须使用独立的 Lettuce 连接工厂，不能使用 Redisson 的连接工厂
 */
@Slf4j
@Configuration
public class RedisMessageListenerConfig {
    
    @Value("${spring.data.redis.host}")
    private String redisHost;
    
    @Value("${spring.data.redis.port}")
    private int redisPort;
    
    @Value("${spring.data.redis.password:}")
    private String redisPassword;
    
    @Value("${spring.data.redis.database:0}")
    private int redisDatabase;
    
    /**
     * 创建独立的 Lettuce 连接工厂（专用于 Pub/Sub）
     * 不使用 Redisson 的连接工厂，因为 Redisson 不完全支持 Spring Data Redis 的 Pub/Sub
     */
    @Bean
    public LettuceConnectionFactory lettuceConnectionFactory() {
        log.info("[Redis Config] ========== 创建独立的 Lettuce 连接工厂 ==========");
        log.info("[Redis Config] Redis 地址: {}:{}", redisHost, redisPort);
        log.info("[Redis Config] Redis 数据库: {}", redisDatabase);
        
        // 配置 Redis 连接信息
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(redisHost);
        config.setPort(redisPort);
        config.setDatabase(redisDatabase);
        
        if (redisPassword != null && !redisPassword.trim().isEmpty()) {
            config.setPassword(redisPassword);
            log.info("[Redis Config] 已配置密码");
        } else {
            log.info("[Redis Config] 未配置密码");
        }
        
        // 配置 Lettuce 客户端
        LettuceClientConfiguration clientConfig = LettuceClientConfiguration.builder()
            .commandTimeout(Duration.ofSeconds(10))
            .build();
        
        LettuceConnectionFactory factory = new LettuceConnectionFactory(config, clientConfig);
        
        log.info("[Redis Config] 正在初始化 Lettuce 连接工厂...");
        factory.afterPropertiesSet(); // 必须调用初始化方法
        
        // 测试连接
        try {
            org.springframework.data.redis.connection.RedisConnection connection = factory.getConnection();
            if (connection != null) {
                log.info("[Redis Config] Lettuce 连接测试成功！");
                connection.close();
            } else {
                log.error("[Redis Config] Lettuce 连接测试失败：连接为 null");
            }
        } catch (Exception e) {
            log.error("[Redis Config] Lettuce 连接测试异常", e);
        }
        
        log.info("[Redis Config] ========== Lettuce 连接工厂创建完成 ==========");
        return factory;
    }
    
    /**
     * 配置 Redis 消息监听器容器
     * 使用独立的 Lettuce 连接工厂
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            LettuceConnectionFactory lettuceConnectionFactory) {
        
        log.info("[Redis Config] 正在初始化 Redis 消息监听器容器...");
        
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(lettuceConnectionFactory);
        
        // 关键配置：设置任务执行器，确保监听线程能正常工作
        container.setTaskExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        
        // 显式启动容器
        container.start();
        log.info("[Redis Config] Redis 消息监听器容器已启动");
        
        return container;
    }
}
