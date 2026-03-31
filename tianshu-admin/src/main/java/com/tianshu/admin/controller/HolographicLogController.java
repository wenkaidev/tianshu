package com.tianshu.admin.controller;

import com.tianshu.common.result.Result;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 全息日志管理 Controller
 * 用于展示 API 调用的四部分报文和耗时信息
 */
@RestController
@RequestMapping("/api/holographic-log")
public class HolographicLogController {

    /**
     * 查询全息日志列表
     * @param traceId 流水号
     * @param bizNo 业务单号
     * @param status 状态
     * @param startDate 开始时间
     * @param endDate 结束时间
     * @param currentPage 当前页码
     * @param pageSize 每页大小
     * @return 分页数据
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String bizNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        
        // 模拟数据
        List<Map<String, Object>> list = new ArrayList<>();
        
        Map<String, Object> item1 = new HashMap<>();
        item1.put("id", 1L);
        item1.put("traceId", "TRACE_" + System.currentTimeMillis() + "_001");
        item1.put("logicalCode", "QUERY_USER_INFO");
        item1.put("physicalCode", "USER_CENTER_API");
        item1.put("statusCode", "SUCCESS");
        item1.put("costTime", 85);
        item1.put("createTime", "2026-03-23 10:30:15");
        list.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("id", 2L);
        item2.put("traceId", "TRACE_" + System.currentTimeMillis() + "_002");
        item2.put("logicalCode", "CREATE_ORDER");
        item2.put("physicalCode", "ORDER_SERVICE_API");
        item2.put("statusCode", "FAILED");
        item2.put("costTime", 1250);
        item2.put("createTime", "2026-03-23 10:28:42");
        list.add(item2);
        
        Map<String, Object> item3 = new HashMap<>();
        item3.put("id", 3L);
        item3.put("traceId", "TRACE_" + System.currentTimeMillis() + "_003");
        item3.put("logicalCode", "PAYMENT_VERIFY");
        item3.put("physicalCode", "PAY_CHANNEL_API");
        item3.put("statusCode", "TIMEOUT");
        item3.put("costTime", 5000);
        item3.put("createTime", "2026-03-23 10:25:30");
        list.add(item3);
        
        Map<String, Object> data = new HashMap<>();
        data.put("list", list);
        data.put("total", list.size());
        
        return Result.success(data);
    }

    /**
     * 查询全息日志详情
     * @param id 日志 ID
     * @return 详情数据
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        Map<String, Object> data = new HashMap<>();
        data.put("traceId", "TRACE_20260323_001234567");
        data.put("statusCode", "SUCCESS");
        data.put("gatewayCost", 85);
        data.put("physicalCost", 68);
        data.put("platformRequest", "{\n  \"requestId\": \"TRACE_20260323_001234567\",\n  \"action\": \"QUERY_USER_INFO\",\n  \"timestamp\": \"2026-03-23 10:30:15\",\n  \"params\": {\n    \"userId\": \"U123456\"\n  }\n}");
        data.put("physicalRequest", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<request>\n  <head>\n    <transId>TRACE_20260323_001234567</transId>\n    <svcCode>USER_CENTER_API</svcCode>\n  </head>\n  <body>\n    <userId>U123456</userId>\n  </body>\n</request>");
        data.put("physicalResponse", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<response>\n  <retCode>SUCCESS</retCode>\n  <retMsg>交易成功</retMsg>\n  <data>\n    <userName>张三</userName>\n    <balance>1000.00</balance>\n  </data>\n</response>");
        data.put("platformResponse", "{\n  \"code\": \"0000\",\n  \"message\": \"success\",\n  \"data\": {\n    \"userName\": \"张三\",\n    \"balance\": 1000.00\n  },\n  \"traceId\": \"TRACE_20260323_001234567\"\n}");
        data.put("errorMsg", "");
        
        return Result.success(data);
    }
}
