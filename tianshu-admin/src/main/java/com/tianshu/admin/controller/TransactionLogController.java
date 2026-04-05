package com.tianshu.admin.controller;

import com.tianshu.admin.service.TransactionLogService;
import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.TransactionLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 天枢交易全息日志控制器
 */
@RestController
@RequestMapping("/api/transaction-log")
@CrossOrigin(origins = "*")
public class TransactionLogController {

    private static final Logger logger = LoggerFactory.getLogger(TransactionLogController.class);

    @Autowired
    private TransactionLogService transactionLogService;

    /**
     * 分页查询日志列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String requestId,
            @RequestParam(required = false) String logicalCode,
            @RequestParam(required = false) String statusCode,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        try {
            logger.info("查询交易日志列表，projectCode={}, requestId={}, currentPage={}, pageSize={}", projectCode, requestId, currentPage, pageSize);

            Map<String, Object> result = transactionLogService.listByPage(
                projectCode, traceId, requestId, logicalCode, statusCode, 
                startTime, endTime, currentPage, pageSize
            );

            return Result.success(result);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 查询日志详情（包含完整报文）
     */
    @GetMapping("/detail/{id}")
    public Result<TransactionLog> detail(@PathVariable Long id) {
        try {
            logger.info("查询交易日志详情，ID={}", id);

            TransactionLog log = transactionLogService.getById(id);
            if (log == null) {
                return Result.error("日志不存在");
            }

            return Result.success(log);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有逻辑接口 CODE（用于搜索下拉框联想）
     */
    @GetMapping("/logical-codes")
    public Result<?> getLogicalCodes(@RequestParam String projectCode) {
        try {
            logger.info("获取项目下的逻辑接口列表，projectCode={}", projectCode);

            // TODO: 调用 LogicalApiService 查询该项目的逻辑接口列表
            // 这里先返回空数组，后续补充
            return Result.success(new Object[]{});
        } catch (Exception e) {
            logger.error("获取失败！异常信息：{}", e.getMessage(), e);
            return Result.error("获取失败：" + e.getMessage());
        }
    }
}
