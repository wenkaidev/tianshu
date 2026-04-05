package com.tianshu.admin.service;

import com.tianshu.dao.entity.TransactionLog;
import com.tianshu.dao.mapper.TransactionLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 天枢交易全息日志 Service
 */
@Service
public class TransactionLogService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionLogService.class);

    @Autowired
    private TransactionLogMapper transactionLogMapper;

    /**
     * 分页查询日志列表（不包含大字段）
     */
    public Map<String, Object> listByPage(String projectCode, String traceId, String requestId,
                                          String logicalCode, String statusCode, 
                                          String startTime, String endTime,
                                          Integer currentPage, Integer pageSize) {
        logger.info("分页查询交易日志，projectCode={}, traceId={}, requestId={}, logicalCode={}, statusCode={}", 
            projectCode, traceId, requestId, logicalCode, statusCode);

        Map<String, Object> result = new HashMap<>();

        try {
            // 构建查询参数
            TransactionLog query = new TransactionLog();
            query.setProjectCode(projectCode);
            query.setTraceId(traceId);
            query.setRequestId(requestId);
            query.setLogicalCode(logicalCode);
            query.setStatusCode(statusCode);
            
            // 处理时间范围
            if (startTime != null && !startTime.isEmpty()) {
                query.setStartTime(startTime);
            }
            if (endTime != null && !endTime.isEmpty()) {
                query.setEndTime(endTime);
            }

            // 计算分页参数
            int offset = (currentPage - 1) * pageSize;
            query.setOffset(offset);
            query.setPageSize(pageSize);

            // 查询列表
            List<TransactionLog> list = transactionLogMapper.listByPage(query);
            logger.info("查询成功，记录数：{}", list.size());

            // 统计总数
            int total = transactionLogMapper.countByPage(query);

            result.put("list", list);
            result.put("total", total);
            result.put("currentPage", currentPage);
            result.put("pageSize", pageSize);

            return result;
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            throw new RuntimeException("查询交易日志失败：" + e.getMessage());
        }
    }

    /**
     * 根据 ID 查询日志详情（包含完整报文）
     */
    public TransactionLog getById(Long id) {
        logger.info("查询交易日志详情，ID={}", id);

        try {
            TransactionLog log = transactionLogMapper.selectById(id);
            if (log == null) {
                logger.warn("日志不存在，ID={}", id);
                return null;
            }

            logger.info("查询成功，requestId={}", log.getRequestId());
            return log;
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            throw new RuntimeException("查询交易日志详情失败：" + e.getMessage());
        }
    }
}
