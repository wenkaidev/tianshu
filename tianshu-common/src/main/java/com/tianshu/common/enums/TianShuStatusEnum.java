package com.tianshu.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 天枢网关 6 态模型
 */
@Getter
public enum TianShuStatusEnum {
    
    // 🟢 成功与正常分支
    SUCCESS("SUCCESS", 200, "网关处理与外呼成功"),
    MOCK("MOCK", 200, "命中网关挡板(逻辑/物理)"),
    CACHE_HIT("CACHE_HIT", 200, "命中网关前置缓存"),

    // 🟡 拦截与业务级异常
    ROUTE_MISS("ROUTE_MISS", 404, "未匹配到有效路由"),
    BLOCKED("BLOCKED", 429, "网关限流/黑名单/防重放拦截"),

    // 🔴 底层物理网络异常
    CONNECT_ERROR("CONNECT_ERROR", 502, "下游物理节点连接失败(Bad Gateway)"),
    TIMEOUT("TIMEOUT", 504, "外呼下游网络超时(Gateway Timeout)"),

    // 🟣 资金安全级状态
    UNKNOWN("UNKNOWN", 500, "下游状态未知(响应超时)，需对账确认"),

    // ⚫️ 兜底系统异常
    ERROR("ERROR", 500, "网关内部或未知异常");

    // 存入数据库的真实 String 值
    private final String code;
    // 映射到前端的 HTTP 状态码
    private final int httpStatus;
    // 状态描述，方便排障
    private final String desc;

    TianShuStatusEnum(String code, int httpStatus, String desc) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.desc = desc;
    }
    
    /**
     * 根据 code 查询 httpStatus
     * @param code 状态码
     * @return httpStatus，查不到返回 500
     */
    public static int getHttpStatusByCode(String code) {
        for (TianShuStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status.getHttpStatus();
            }
        }
        return 500;
    }
    
}
