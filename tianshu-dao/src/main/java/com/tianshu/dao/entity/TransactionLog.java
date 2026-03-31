package com.tianshu.dao.entity;

import lombok.Data;

import java.util.Date;

/**
 * 天枢交易全息日志实体
 */
@Data
public class TransactionLog {

    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 所属项目编码
     */
    private String projectCode;

    /**
     * 网关请求流水号 (平台内部唯一生成，代表一次独立的调用)
     */
    private String requestId;

    /**
     * 全局追踪流水号 (由外部传入，串联微服务调用树，允许重复)
     */
    private String traceId;

    /**
     * 业务编号 (如订单号)
     */
    private String bizNo;

    /**
     * 请求的逻辑接口 CODE
     */
    private String logicalCode;

    /**
     * 命中的路由映射 CODE
     */
    private String mappingCode;

    /**
     * 实际流转的物理接口 CODE
     */
    private String physicalCode;

    /**
     * 调用方 IP(请求网关的客户端真实 IP)
     */
    private String clientIp;

    /**
     * 网关节点 IP(处理本次请求的天枢服务器 IP)
     */
    private String gatewayIp;

    /**
     * 平台接收请求报文 (入站)
     */
    private String platformReq;

    /**
     * 平台返回响应报文 (出站)
     */
    private String platformResp;

    /**
     * 发起物理请求报文 (外呼)
     */
    private String physicalReq;

    /**
     * 接收物理响应报文 (外呼返回)
     */
    private String physicalResp;

    /**
     * 当前重试次数
     */
    private Integer retryCount;

    /**
     * 天枢处理总耗时 (毫秒)
     */
    private Integer costTime;

    /**
     * 下游物理接口耗时 (毫秒)
     */
    private Integer physicalCostTime;

    /**
     * 核心状态：SUCCESS, MOCK, TIMEOUT, ROUTE_MISS, ERROR, BLOCKED
     */
    private String statusCode;

    /**
     * 异常明细 (具体的超时原因、脚本报错堆栈等详细错误信息)
     */
    private String errorMsg;

    /**
     * 请求到达时间
     */
    private Date createTime;

    /**
     * 日志更新时间
     */
    private Date updateTime;

    // ==================== 非数据库字段，仅用于查询 ====================

    /**
     * 开始时间（查询条件）
     */
    private transient String startTime;

    /**
     * 结束时间（查询条件）
     */
    private transient String endTime;

    /**
     * 分页偏移量
     */
    private transient Integer offset;

    /**
     * 分页大小
     */
    private transient Integer pageSize;
}
