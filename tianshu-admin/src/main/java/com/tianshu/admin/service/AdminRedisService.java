package com.tianshu.admin.service;

import com.tianshu.common.constant.RedisKeyConst; // 引入我们在 common 中统一定义的 Key
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 *  控制面专属：Admin Redis 服务
 * 封装"民用武器",采用同步阻塞 API,主打简单、稳定、语义清晰
 */
@Slf4j
@Service
public class AdminRedisService {

    private final StringRedisTemplate stringRedisTemplate;

    public AdminRedisService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    // ==========================================
    // 武器一：全网广播 (Pub/Sub)
    // ==========================================
    /**
     * 通知所有 Router 节点某接口配置已更新
     * @param apiCode 发生变更的逻辑接口编码
     */
    public void publishConfigUpdate(String apiCode) {
        // 组装简单的 JSON 消息体，或者直接发 apiCode
        String message = String.format("{\"action\":\"UPDATE\", \"apiCode\":\"%s\", \"timestamp\":%d}", 
                                        apiCode, System.currentTimeMillis());
        
        stringRedisTemplate.convertAndSend(RedisKeyConst.TOPIC_CONFIG_UPDATE, message);
        log.info("[Admin Redis] 已发布路由配置变更广播，ApiCode: {}", apiCode);
    }

    // ==========================================
    // 武器二：黑名单管理 (Set 结构)
    // ==========================================
    /**
     * 将恶意 IP 加入网关全局黑名单
     */
    public void addIpToBlacklist(String ip) {
        stringRedisTemplate.opsForSet().add(RedisKeyConst.CACHE_BLACKLIST_IP, ip);
        log.info("[Admin Redis] IP {} 已被加入全局黑名单", ip);
    }

    /**
     * 将 IP 移出黑名单
     */
    public void removeIpFromBlacklist(String ip) {
        stringRedisTemplate.opsForSet().remove(RedisKeyConst.CACHE_BLACKLIST_IP, ip);
        log.info("[Admin Redis] IP {} 已从全局黑名单移除", ip);
    }

    // ==========================================
    // 武器三：紧急缓存干预 (Key 驱逐)
    // ==========================================
    /**
     * 紧急清理某个业务接口在网关层的缓存
     * @param bizCacheKey Router 层生成的业务缓存 Key
     */
    public void evictBusinessCache(String bizCacheKey) {
        Boolean deleted = stringRedisTemplate.delete(bizCacheKey);
        if (Boolean.TRUE.equals(deleted)) {
            log.info("[Admin Redis] 业务缓存 {} 已被管理员强制清理", bizCacheKey);
        }
    }
}
