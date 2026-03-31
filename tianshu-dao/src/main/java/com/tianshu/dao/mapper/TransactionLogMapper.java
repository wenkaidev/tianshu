package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.TransactionLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 天枢交易全息日志 Mapper
 */
@Mapper
public interface TransactionLogMapper {

    /**
     * 根据 ID 查询日志详情（包含完整报文）
     */
    TransactionLog selectById(@Param("id") Long id);

    /**
     * 分页查询日志列表（不包含大字段）
     */
    List<TransactionLog> listByPage(TransactionLog log);

    /**
     * 统计总数
     */
    int countByPage(TransactionLog log);

    /**
     * 批量插入日志记录
     * @param logList 日志列表
     * @return 插入的记录数
     */
    int saveBatch(@Param("logList") List<TransactionLog> logList);
}
