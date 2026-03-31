package com.tianshu.router.logging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 后台日志写入器
 * 定时从 Buffer 取出数据，直接调用 TransactionLogMapper.saveBatch()
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AsyncLogWriter {
    
    // TODO: 实现后台线程定时批量写入数据库
    
}
