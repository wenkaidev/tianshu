package com.tianshu.common.model;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 逻辑 API 配置（缓存载体类）
 * 用于 Router 模块内存缓存，包含完整的路由编排信息
 */
@Data
public class LogicalApiConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 所属项目编码
     */
    private String projectCode;

    /**
     * 逻辑接口 CODE(网关入口标识，如 /api/v1/order)
     */
    private String logicalCode;

    /**
     * 逻辑接口名称
     */
    private String apiName;

    /**
     * 接口业务描述
     */
    private String description;

    /**
     * 是否异步执行 (0-同步等待，1-异步直接返回接收成功)
     */
    private Integer isAsync;

    /**
     * 是否开启重试 (0-不重试，1-开启重试)
     */
    private Integer isRetry;

    /**
     * 最大重试次数 (开启重试时有效)
     */
    private Integer maxRetryCount;

    /**
     * 逻辑层 Mock 开关 (0-关闭，1-开启)
     */
    private Integer isMock;

    /**
     * 逻辑层 Mock 响应报文
     */
    private String mockResponse;

    /**
     * 状态 (0-停用，1-启用)
     */
    private Integer status;

    /**
     * 路由映射列表（包含多个路由规则）
     */
    private List<RouteMappingConfig> routes;
}
