package com.tianshu.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 天枢网关 6 态模型
 */
@Getter
@AllArgsConstructor
public enum TianShuStatusEnum {
    
    SUCCESS("SUCCESS", "成功", "请求成功处理"),
    MOCK("MOCK", "Mock", "返回 Mock 数据"),
    TIMEOUT("TIMEOUT", "超时", "远程调用超时"),
    ROUTE_MISS("ROUTE_MISS", "路由未命中", "未找到匹配的路由规则"),
    ERROR("ERROR", "错误", "系统异常或业务错误"),
    BLOCKED("BLOCKED", "阻断", "触发限流/熔断防护");
    
    private final String code;
    private final String name;
    private final String description;
    
    public static TianShuStatusEnum fromCode(String code) {
        for (TianShuStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的状态码：" + code);
    }
}
