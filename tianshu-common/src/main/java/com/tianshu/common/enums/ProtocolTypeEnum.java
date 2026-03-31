package com.tianshu.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 协议类型枚举
 */
@Getter
@AllArgsConstructor
public enum ProtocolTypeEnum {
    
    HTTP(1, "HTTP", "超文本传输协议"),
    HTTPS(2, "HTTPS", "安全的 HTTP 协议"),
    TCP(3, "TCP", "传输控制协议"),
    GRPC(4, "gRPC", "高性能 RPC 框架"),
    DUBBO(5, "Dubbo", "阿里巴巴 RPC 框架"),
    CUSTOM(6, "CUSTOM", "自定义协议");
    
    private final Integer code;
    private final String name;
    private final String description;
    
    public static ProtocolTypeEnum fromName(String name) {
        for (ProtocolTypeEnum protocol : values()) {
            if (protocol.getName().equalsIgnoreCase(name)) {
                return protocol;
            }
        }
        throw new IllegalArgumentException("未知的协议类型：" + name);
    }
}
