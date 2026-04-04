package com.tianshu.router.core.metrics;

import com.tianshu.router.core.context.TianShuContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

/**
 * 🌟 天枢 - 基于 Redis 的极致性能监控打点器
 */
@Slf4j
@Component
public class RedisMetricsReporter {

    private final StringRedisTemplate redisTemplate;

    // 🌟 内存蓄水池：使用 LongAdder 在极高并发下规避 CAS 冲突
    // Key: "yyyyMMddHHmm:apiCode:metricType"
    private ConcurrentHashMap<String, LongAdder> localBuffer = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public RedisMetricsReporter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 网关请求结束时，调用此方法 (极速，纯内存操作)
     */
    public void report(TianShuContext context, long costTime) {
        String apiCode = context.getLogicalApiCode();
        String status = context.getStatusCode();

        // 算出当前属于哪一分钟的桶
        String minuteBucket = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));

        // 1. 增加总请求数
        incrementLocal(minuteBucket, apiCode, "total", 1);

        // 2. 增加特定状态数 (SUCCESS, ERROR, TIMEOUT 等)
        incrementLocal(minuteBucket, apiCode, status, 1);

        // 3. 累加总耗时 (为了后续算平均耗时)
        incrementLocal(minuteBucket, apiCode, "cost", costTime);
    }

    private void incrementLocal(String minuteBucket, String apiCode, String metric, long value) {
        String bufferKey = minuteBucket + ":" + apiCode + ":" + metric;
        localBuffer.computeIfAbsent(bufferKey, k -> new LongAdder()).add(value);
    }

    /**
     * 🌟 异步刷盘引擎：每 3 秒执行一次，将内存数据打包送入 Redis
     */
    @PostConstruct
    public void startFlushTask() {
        scheduler.scheduleAtFixedRate(() -> {
            if (localBuffer.isEmpty()) return;

            // 1. 瞬间切换蓄水池 (指针替换，不阻塞新的请求流入)
            ConcurrentHashMap<String, LongAdder> snapshot = localBuffer;
            localBuffer = new ConcurrentHashMap<>();

            try {
                // 2. 开启 Redis Pipeline 管道，将几百次网络 I/O 压缩为 1 次！
                redisTemplate.executePipelined((org.springframework.data.redis.connection.RedisConnection connection) -> {
                    for (Map.Entry<String, LongAdder> entry : snapshot.entrySet()) {
                        String[] parts = entry.getKey().split(":");
                        String bucketTime = parts[0];
                        String apiCode = parts[1];
                        String metric = parts[2];
                        long val = entry.getValue().sum();

                        if (val > 0) {
                            String redisKey = "tianshu:metrics:" + bucketTime;
                            byte[] rawKey = redisTemplate.getStringSerializer().serialize(redisKey);
                            byte[] rawHashKey = redisTemplate.getStringSerializer().serialize(apiCode + ":" + metric);
                            byte[] rawHashValue = redisTemplate.getStringSerializer().serialize(String.valueOf(val));

                            // 执行 HINCRBY
                            connection.hIncrBy(rawKey, rawHashKey, val);

                            // 顺手续期 TTL 为 25 小时 (90000秒)
                            connection.expire(rawKey, 90000);
                        }
                    }
                    return null;
                });
            } catch (Exception e) {
                log.error("[Metrics] 异步刷新监控数据到 Redis 失败，丢弃本轮快照", e);
            }
        }, 3, 3, TimeUnit.SECONDS); // 每 3 秒刷一次
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdown();
    }
}