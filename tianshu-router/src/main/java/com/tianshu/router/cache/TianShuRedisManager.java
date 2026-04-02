package com.tianshu.router.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 天枢 Redis 操作管理器
 * 封装 Redis 的 Get/Set/TTL/分布式锁等常用操作
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TianShuRedisManager {
    
    private final RedissonClient redissonClient;
    
    // ==================== 基础 String 操作 ====================
    
    /**
     * 设置值（永不过期）
     */
    public <T> void set(String key, T value) {
        RBucket<T> bucket = redissonClient.getBucket(key);
        bucket.set(value);
        log.debug("[Redis] SET key={}", key);
    }
    
    /**
     * 设置值（带过期时间）
     * @param key 键
     * @param value 值
     * @param ttlSeconds 过期时间（秒）
     */
    public <T> void setEx(String key, T value, long ttlSeconds) {
        RBucket<T> bucket = redissonClient.getBucket(key);
        bucket.set(value, ttlSeconds, TimeUnit.SECONDS);
        log.debug("[Redis] SETEX key={} ttl={}s", key, ttlSeconds);
    }
    
    /**
     * 获取值
     */
    public <T> T get(String key, Class<T> clazz) {
        RBucket<T> bucket = redissonClient.getBucket(key);
        T value = bucket.get();
        log.debug("[Redis] GET key={} result={}", key, value != null ? "found" : "null");
        return value;
    }
    
    /**
     * 删除键
     */
    public boolean delete(String key) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        boolean deleted = bucket.delete();
        log.debug("[Redis] DEL key={} result={}", key, deleted);
        return deleted;
    }
    
    /**
     * 检查键是否存在
     */
    public boolean exists(String key) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        return bucket.isExists();
    }
    
    /**
     * 设置 TTL（秒）
     */
    public boolean expire(String key, long ttlSeconds) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        boolean success = bucket.expire(ttlSeconds, TimeUnit.SECONDS);
        log.debug("[Redis] EXPIRE key={} ttl={}s result={}", key, ttlSeconds, success);
        return success;
    }
    
    /**
     * 获取剩余 TTL（秒）
     */
    public long getTTL(String key) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        long ttl = bucket.remainTimeToLive();
        return ttl > 0 ? ttl / 1000 : -1; // 转换为秒
    }
    
    /**
     * 原子性设置值（SETNX 命令）
     * 仅当键不存在时设置成功，用于实现分布式锁和幂等性校验
     * @param key 键
     * @param value 值
     * @param ttlSeconds 过期时间（秒）
     * @return 是否设置成功（true=第一次请求，false=重复请求）
     */
    public <T> boolean trySetNx(String key, T value, long ttlSeconds) {
        RBucket<T> bucket = redissonClient.getBucket(key);
        boolean success = bucket.trySet(value, ttlSeconds, TimeUnit.SECONDS);
        log.debug("[Redis] SETNX key={} ttl={}s result={}", key, ttlSeconds, success);
        return success;
    }
    
    // ==================== Hash 操作 ====================
    
    /**
     * 获取 Map 缓存
     */
    public <K, V> RMap<K, V> getMap(String mapName) {
        return redissonClient.getMap(mapName);
    }
    
    /**
     * Hash Set
     */
    public <K, V> void hSet(String mapName, K field, V value) {
        RMap<K, V> map = getMap(mapName);
        map.put(field, value);
        log.debug("[Redis] HSET map={} field={}", mapName, field);
    }
    
    /**
     * Hash Get
     */
    public <K, V> V hGet(String mapName, K field) {
        RMap<K, V> map = getMap(mapName);
        return map.get(field);
    }
    
    /**
     * Hash Delete
     */
    public <K, V> V hDelete(String mapName, K field) {
        RMap<K, V> map = getMap(mapName);
        return map.remove(field);
    }
    
    // ==================== 分布式锁操作 ====================
    
    /**
     * 尝试获取分布式锁（阻塞）
     * @param lockKey 锁键
     * @return 锁对象
     */
    public RLock lock(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        lock.lock();
        log.debug("[Redis] LOCK acquired key={}", lockKey);
        return lock;
    }
    
    /**
     * 尝试获取分布式锁（带超时）
     * @param lockKey 锁键
     * @param waitTime 等待时间（秒）
     * @param leaseTime 持有时间（秒），-1 表示永不过期
     * @return 是否成功获取锁
     */
    public boolean tryLock(String lockKey, long waitTime, long leaseTime) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            boolean success = lock.tryLock(waitTime, leaseTime, TimeUnit.SECONDS);
            log.debug("[Redis] TRYLOCK key={} wait={}s lease={}s result={}", 
                lockKey, waitTime, leaseTime, success);
            return success;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[Redis] TRYLOCK interrupted key={}", lockKey, e);
            return false;
        }
    }
    
    /**
     * 释放分布式锁
     */
    public void unlock(RLock lock) {
        if (lock != null && lock.isHeldByCurrentThread()) {
            lock.unlock();
            log.debug("[Redis] UNLOCK released key={}", lock.getName());
        }
    }
    
    /**
     * 强制释放锁
     */
    public void forceUnlock(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        if (lock.isLocked()) {
            lock.forceUnlock();
            log.warn("[Redis] FORCEUNLOCK key={}", lockKey);
        }
    }
    
    // ==================== 原子计数操作 ====================
    
    /**
     * 原子递增
     */
    public long increment(String key) {
        RBucket<Long> bucket = redissonClient.getBucket(key);
        Long currentValue = bucket.get();
        if (currentValue == null) {
            bucket.set(1L);
            return 1L;
        }
        Long newValue = currentValue + 1;
        bucket.set(newValue);
        log.debug("[Redis] INCR key={} newValue={}", key, newValue);
        return newValue;
    }
    
    /**
     * 原子递减
     */
    public long decrement(String key) {
        RBucket<Long> bucket = redissonClient.getBucket(key);
        Long currentValue = bucket.get();
        if (currentValue == null) {
            bucket.set(-1L);
            return -1L;
        }
        Long newValue = currentValue - 1;
        bucket.set(newValue);
        log.debug("[Redis] DECR key={} newValue={}", key, newValue);
        return newValue;
    }
    
    // ==================== 批量操作 ====================
    
    /**
     * 批量删除 keys
     */
    public void deleteBatch(String... keys) {
        for (String key : keys) {
            delete(key);
        }
    }
    
    /**
     * 批量删除 keys（使用 pattern）
     */
    public void deleteByPattern(String pattern) {
        redissonClient.getKeys().deleteByPattern(pattern);
        log.debug("[Redis] DELETEBY_PATTERN pattern={}", pattern);
    }
}
