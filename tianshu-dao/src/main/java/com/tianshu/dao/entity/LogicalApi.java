package com.tianshu.dao.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 逻辑接口实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LogicalApi extends BaseEntity {

    private static final long serialVersionUID = 1L;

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
     * 绑定的物理接口数量（非数据库字段，仅用于查询展示）
     */
    private transient Integer targetCount;
}
