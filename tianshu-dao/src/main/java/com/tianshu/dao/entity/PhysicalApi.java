package com.tianshu.dao.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 天枢 - 物理接口实体类
 * 
 * @author tianshu
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PhysicalApi extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目编码
     */
    private String projectCode;

    /**
     * 物理接口 CODE(项目内唯一)
     */
    private String physicalCode;

    /**
     * 物理接口名称
     */
    private String apiName;

    /**
     * 协议类型 (HTTP, TCP, CUSTOM)
     */
    private String protocolType;

    // === HTTP 专有配置 ===
    
    /**
     * 请求地址 (HTTP 适用，支持多环境 JSON)
     */
    private String requestUrl;

    /**
     * 请求 Content-Type(HTTP 适用，如：application/json, text/xml)
     */
    private String httpContentType;

    /**
     * 建连超时时间 (毫秒)
     */
    private Integer connectTimeoutMs;

    /**
     * 响应读取超时时间 (毫秒)
     */
    private Integer readTimeoutMs;

    // === TCP 专有配置 ===
    
    /**
     * 目标 IP(TCP 适用)
     */
    private String targetIp;

    /**
     * 目标端口 (TCP 适用)
     */
    private Integer targetPort;

    /**
     * 报文字符集 (TCP 适用，如：UTF-8, GBK)
     */
    private String tcpCharset;

    /**
     * 长度域字节数 (TCP 适用，通常为 2 或 4)
     */
    private Integer tcpLengthFieldLength;

    /**
     * 长度计算方式/补偿方式 (TCP 适用，如：INCLUDE_HEADER, EXCLUDE_HEADER, 或配置具体的补偿字节数)
     */
    private String tcpLengthCalcType;

    // === 自定义与其他配置 ===
    
    /**
     * 自定义调用类全限定名 (CUSTOM 适用)
     */
    private String customClassName;

    /**
     * 请求报文模板 (包含${}变量配置，将组装好的报文转成对应协议发送)
     */
    private String requestTemplate;

    // === 网络与 Mock 配置 ===
    
    /**
     * 物理层 Mock 开关 (0-关闭，1-开启)
     */
    private Integer isMock;

    /**
     * 物理层 Mock 响应报文
     */
    private String mockResponse;

    /**
     * 逻辑删除 (0-正常，1-删除)
     */
    private Integer isDeleted;
}
