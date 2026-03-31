package com.tianshu.common.constant;

public class RedisKeyConst {
    // Pub/Sub 广播频道前缀
    public static final String TOPIC_CONFIG_UPDATE = "tianshu:topic:config:update";

    // 黑名单 IP 集合 Key
    public static final String CACHE_BLACKLIST_IP = "tianshu:cache:blacklist:ip";

    // 业务缓存前缀
    public static final String CACHE_BUSINESS_PREFIX = "tianshu:biz:";
}