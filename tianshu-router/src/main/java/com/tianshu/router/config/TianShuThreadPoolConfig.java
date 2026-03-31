package com.tianshu.router.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 天枢核心线程池配置
 * 为网关异步请求提供自定义线程池支持
 */
@Data
@Configuration
@EnableAsync
@ConfigurationProperties(prefix = "tianshu.router.thread-pool")
public class TianShuThreadPoolConfig {
    
    /**
     * 核心线程数
     */
    private int coreSize = 16;
    
    /**
     * 最大线程数
     */
    private int maxSize = 64;
    
    /**
     * 队列容量
     */
    private int queueCapacity = 2048;
    
    /**
     * 线程空闲时间（秒）
     */
    private int keepAliveSeconds = 60;
    
    /**
     * 线程名前缀
     */
    private String threadNamePrefix = "tianshu-async-";
    
    /**
     * 配置自定义异步线程池
     * 用于处理网关的异步请求和日志投递
     * 
     * @return 自定义线程池执行器
     */
    @Bean(name = "tianshuAsyncExecutor")
    public Executor tianshuAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        // 核心线程数
        executor.setCorePoolSize(coreSize);
        
        // 最大线程数
        executor.setMaxPoolSize(maxSize);
        
        // 队列容量
        executor.setQueueCapacity(queueCapacity);
        
        // 线程空闲存活时间
        executor.setKeepAliveSeconds(keepAliveSeconds);
        
        // 线程名前缀
        executor.setThreadNamePrefix(threadNamePrefix);
        
        // 拒绝策略：由调用线程处理（避免任务丢失）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        
        // 等待所有任务结束后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        
        // 设置优雅关闭超时时间（秒）
        executor.setAwaitTerminationSeconds(60);
        
        // 初始化线程池
        executor.initialize();
        
        return executor;
    }
}
