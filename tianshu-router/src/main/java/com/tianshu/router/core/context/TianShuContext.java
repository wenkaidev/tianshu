package com.tianshu.router.core.context;

import lombok.Data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢天枢极简版上下文 POJO
 * 承载请求链路中的所有状态和数据
 */
@Data
public class TianShuContext {

    // =====================================================================
    // 区块 1：入站基础信息 (对应 t_tianshu_transaction_log 的基础字段)
    // 填充时机：Tomcat 接入层 & GlobalLogInitFilter (Order: -100)
    // =====================================================================
    private String requestId;            // 天枢内部唯一流水号 (UUID)
    private String traceId;              // 全局链路追踪号 (从 Header 中提取，如 X-B3-TraceId)
    private String clientIp;             // 真实客户端 IP
    private String requestMethod;        // HTTP 方法 (GET, POST 等)
    private String requestPath;          // 原始请求路径 (如 /api/v1/user/info)
    private Map<String, String> requestHeaders; // 原始请求头 (用于下游透传或鉴权)
    private long startTime;              // 天枢接收到请求的绝对毫秒时间戳
    private long endTime;              // 天枢处理完请求的绝对毫秒时间戳

    // =====================================================================
    // 区块 2：逻辑路由元数据 (对应 t_tianshu_logical_api & t_tianshu_route_mapping)
    // 填充时机：LogicalRouteMatchFilter (Order: 20) 从内存缓存中拉取
    // =====================================================================
    private String logicalApiCode;       // 命中的逻辑接口编码
    private Integer isLogicalMock;       // 是否开启逻辑层挡板 (1:是 0:否)
    private String logicalMockResponse;  // 逻辑层挡板响应报文 (JSON)

    private String routeMappingId;       // 命中的底层路由规则 ID
    private String strategyChainJson;    // 绑定的策略链 JSON 数组 (含 PRE 和 POST 脚本 ID)
    private String responseTemplate;     // 响应报文渲染模板 (如 {"code":"200", "data": ${physicalResp}})

    // =====================================================================
    // 区块 3：物理外呼元数据 (对应 t_tianshu_physical_api)
    // 填充时机：LogicalRouteMatchFilter (Order: 20) 连带拉取
    // =====================================================================
    private String physicalApiId;        // 目标物理接口 ID
    private String protocolType;         // 协议类型 (HTTP, TCP, CUSTOM)
    private String physicalUrl;          // 目标物理 URL / IP端口
    private Integer physicalTimeout;     // 外呼超时时间 (毫秒)
    private String requestTemplate;      // 外呼请求报文渲染模板
    private Integer isPhysicalMock;      // 是否开启物理层挡板 (1:是 0:否)
    private String physicalMockResponse; // 物理层挡板响应报文

    // =====================================================================
    // 区块 4：四大核心报文载体 (对应 t_tianshu_transaction_log 的 longtext 字段)
    // 填充时机：贯穿整个责任链生命周期
    // =====================================================================
    private String platformReqBody;      // 1. 接收到的原始请求 Body (EntryController 填充)
    private String physicalReqBody;      // 2. 渲染后发给下游的真实报文 (RequestRenderFilter 填充)
    private String physicalRespBody;     // 3. 下游返回的原始报文 (ProtocolInvoker 填充)
    private String platformRespBody;     // 4. 渲染后返回给前端的最终报文 (ResponseRenderFilter 填充)

    // =====================================================================
    // 区块 5：执行状态与度量指标 (对应 t_tianshu_transaction_log 的结果字段)
    // 填充时机：Engine 的 catch 块 & ProtocolInvoker & RedisCacheFilter
    // =====================================================================
    private String statusCode = "SUCCESS"; // 最终状态 (SUCCESS, ERROR, TIMEOUT, MOCK, CACHE_HIT)
    private String errorMsg;             // 异常堆栈或错误描述 (限长 2000)
    private long physicalCostTime = 0;   // 真实网络外呼耗时 (毫秒)

    // =====================================================================
    // 区块 6：动态数据池 (业务解耦与运行时扩展)
    // =====================================================================
    /**
     * 业务数据池：专供 Groovy 脚本 (t_tianshu_strategy_template) 和 ${} 模板引擎使用。
     * 脚本可以将解密后的 userId、提取的 amount 放入此 Map。模板引擎直接从中取值。
     */
    private final Map<String, Object> businessData = new ConcurrentHashMap<>(16);

    /**
     * 系统扩展池：供各个 TianShuFilter 之间安全地传递 Java 内部对象。
     * 例如：RateLimitFilter 验证完毕后，将 remainingTokens 放进来，打日志时取用。
     */
    private final Map<String, Object> systemExtMap = new ConcurrentHashMap<>(8);
    
    /**
     * 初始化上下文
     */
    public static TianShuContext init() {
        TianShuContext context = new TianShuContext();
        context.setTraceId(java.util.UUID.randomUUID().toString());
        context.setStartTime(System.currentTimeMillis());
        return context;
    }
    
    /**
     * 标记完成状态
     */
    public void markSuccess() {
        this.endTime = System.currentTimeMillis();
    }
    
    /**
     * 标记错误状态
     */
    public void markError(String message, Throwable e) {
        this.endTime = System.currentTimeMillis();
        this.errorMsg = message;
    }
    
    /**
     * 计算耗时（毫秒）
     */
    public Long getCostTime() {
        return endTime - startTime;
    }
}
