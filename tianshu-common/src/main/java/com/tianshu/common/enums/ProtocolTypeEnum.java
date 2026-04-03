package com.tianshu.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 协议类型枚举
 */
@Getter
@AllArgsConstructor
public enum ProtocolTypeEnum {
    
    HTTP("HTTP", "HTTP", "超文本传输协议"),
    TCP("TCP", "TCP", "传输控制协议"),
    OPENFEIGN("OpenFeign", "OpenFeign", "OpenFeign远程调用"),
    GRPC("gRPC", "gRPC", "高性能 RPC 框架"),
    DUBBO("Dubbo", "Dubbo", "阿里巴巴 RPC 框架"),
    CUSTOM("CUSTOM", "CUSTOM", "自定义协议");
    
    private final String code;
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
