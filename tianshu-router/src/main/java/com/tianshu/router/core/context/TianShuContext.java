package com.tianshu.router.core.context;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.model.LogicalApiConfig;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.common.model.RouteMappingConfig;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.net.InetAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天枢上下文
 * 承载请求链路中的所有状态和数据
 */
@Slf4j
@Data
public class TianShuContext {

    // =====================================================================
    // 区块 1：入站基础信息 (对应 t_tianshu_transaction_log 的基础字段)
    // 填充时机：Tomcat 接入层 & GlobalLogInitFilter (Order: -100)
    // =====================================================================
    private String requestId;            // 天枢内部唯一流水号 (UUID)
    private String traceId;              // 全局链路追踪号 (从 Header 中提取，如 X-B3-TraceId)
    private String clientIp;             // 真实客户端 IP
    private String gatewayIp;             // 真实天枢 IP
    private String requestMethod;        // HTTP 方法 (GET, POST 等)
    private String requestPath;          // 原始请求路径 (如 /api/v1/user/info)
    private Map<String, String> requestHeaders; // 原始请求头 (用于下游透传或鉴权)
    private long startTime;              // 天枢接收到请求的绝对毫秒时间戳
    private long endTime;              // 天枢处理完请求的绝对毫秒时间戳

    // =====================================================================
    // 区块 2：配置元数据
    // 填充时机：LogicalRouteMatchFilter (Order: 20) 从内存缓存中拉取
    // =====================================================================
    private String logicalApiCode;       // 命中的逻辑接口编码
    private LogicalApiConfig logicalApiConfig;
    private RouteMappingConfig routeMappingConfig;
    private PhysicalApiConfig physicalApiConfig;

    // =====================================================================
    // 区块 3：四大核心报文载体 (对应 t_tianshu_transaction_log 的 longtext 字段)
    // 填充时机：贯穿整个责任链生命周期
    // =====================================================================
    private String platformReqBody;      // 1. 接收到的原始请求 Body (EntryController 填充)
    private String physicalReqBody;      // 2. 渲染后发给下游的真实报文 (RequestRenderFilter 填充)
    private String physicalRespBody;     // 3. 下游返回的原始报文 (ProtocolInvoker 填充)
    private String platformRespBody;     // 4. 渲染后返回给前端的最终报文 (ResponseRenderFilter 填充)

    // =====================================================================
    // 区块 4：执行状态与度量指标 (对应 t_tianshu_transaction_log 的结果字段)
    // 填充时机：Engine 的 catch 块 & ProtocolInvoker & RedisCacheFilter
    // =====================================================================
    private String statusCode = TianShuStatusEnum.SUCCESS.getCode(); // 最终状态
    private String errorMsg;             // 异常堆栈或错误描述 (限长 2000)
    private long physicalCostTime = 0;   // 真实网络外呼耗时 (毫秒)

    // =====================================================================
    // 区块 5：动态数据池 (业务解耦与运行时扩展)
    // =====================================================================
    /**
     * 业务数据池：专供 Groovy 脚本 (t_tianshu_strategy_template) 和 ${} 模板引擎使用。
     * 脚本可以将解密后的 userId、提取的 amount 放入此 Map。模板引擎直接从中取值。
     */
    private final Map<String, Object> businessData = new ConcurrentHashMap<>(16);

    /**
     * 系统扩展池：供各个 TianShuFilter 之间安全地传递 Java 内部对象。
     */
    private final Map<String, Object> systemExtMap = new ConcurrentHashMap<>(8);
    
    /**
     * 初始化上下文
     */
    public static TianShuContext init() {
        TianShuContext context = new TianShuContext();
        context.setStartTime(System.currentTimeMillis());
        return context;
    }

    /**
     * 设置网关 IP（自动获取本机真实 IP）
     */
    public void setGatewayIp() {
        try {
            // 获取本机 InetAddress（会自动选择对外的网卡 IP）
            InetAddress inetAddress = InetAddress.getLocalHost();
            String hostAddress = inetAddress.getHostAddress();

            // 处理 IPv6 的本地回环地址
            if ("0:0:0:0:0:0:0:1".equals(hostAddress)) {
                this.gatewayIp = "127.0.0.1";
            } else {
                this.gatewayIp = hostAddress;
            }

            log.debug("[TianShu Context] 网关 IP: {}", this.gatewayIp);
        } catch (Exception e) {
            // 极端情况下（如 DNS 解析失败），使用兜底值
            this.gatewayIp = "127.0.0.1";
            log.warn("[TianShu Context] 无法获取网关 IP, 使用默认值 127.0.0.1", e);
        }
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
    public void markError(String statusCode, String message) {
        this.endTime = System.currentTimeMillis();
        this.statusCode = statusCode;
        this.errorMsg = message;
    }
    
    /**
     * 计算耗时（毫秒）
     */
    public Long getCostTime() {
        // 如果 endTime 还未设置，使用当前时间
        long end = (endTime > 0) ? endTime : System.currentTimeMillis();
        return end - startTime;
    }
}
