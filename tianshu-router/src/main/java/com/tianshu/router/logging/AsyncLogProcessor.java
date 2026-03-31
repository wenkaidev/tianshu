package com.tianshu.router.logging;

import com.tianshu.dao.entity.TransactionLog;
import com.tianshu.dao.mapper.TransactionLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * 🌟 天枢网关 - 全息日志异步缓冲池与批处理调度器
 * 职责：非阻塞接收网关日志 -> 内存暂存 -> 定时/定量批量刷入数据库 -> 优雅停机兜底
 */
@Slf4j
@Component
public class AsyncLogProcessor {

    // 优化点 1: 使用 ArrayBlockingQueue 预分配连续内存，告别 Linked 链表的疯狂 GC
    private final BlockingQueue<TransactionLog> buffer = new ArrayBlockingQueue<>(10000);

    // 每次批量入库的最大条数，防止单条 SQL 体积过大撑爆 MySQL max_allowed_packet
    private static final int BATCH_SIZE = 500;

    @Autowired
    private TransactionLogMapper transactionLogMapper;

    /**
     * 1. 接收网关引擎投递的日志 (生产者：由网关核心线程调用)
     * 极其轻量，绝不阻塞。如果超大流量打满 10000 条没来得及消费，果断丢弃以保全网关可用性。
     */
    public void offer(TransactionLog logEntity) {
        if (!buffer.offer(logEntity)) {
            log.warn("[TianShu Log] 异步日志缓冲池已满，网关承压，丢弃请求日志：{}", logEntity.getRequestId());
        }
    }

    /**
     * 2. 定时批量消费并入库 (消费者：由 Spring 调度线程池调用)
     * 每 1000 毫秒准时执行一次，将 buffer 中的数据抽干并写入 DB
     */
    @Scheduled(fixedDelay = 1000)
    public void flushToDb() {
        if (buffer.isEmpty()) {
            return;
        }

        List<TransactionLog> batchList = new ArrayList<>(BATCH_SIZE);

        // 优化点 2: drainTo 极其高效，一次性批量转移数据，大幅减少并发锁竞争
        buffer.drainTo(batchList, BATCH_SIZE);

        if (!batchList.isEmpty()) {
            executeBatchInsert(batchList);
        }
    }

    /**
     * 3. 核心入库逻辑 (包含防腐与隔离)
     */
    private void executeBatchInsert(List<TransactionLog> batchList) {
        try {
            transactionLogMapper.saveBatch(batchList);
            log.debug("[TianShu Log] 成功异步批量写入网关日志 {} 条", batchList.size());
        } catch (Exception e) {
            log.error("[TianShu Log] 异步批量写库失败，丢失日志 {} 条", batchList.size(), e);
        }
    }

    /**
     * 4. 优雅停机钩子
     * 仅在 Spring 容器正常关闭时执行（如 kill -15、applicationContext.close()）
     * 注意：kill -9、JVM 崩溃、断电等强制终止场景不会触发此方法
     */
    @PreDestroy
    public void onShutdown() {
        log.info("[TianShu Log] ⚠️ 网关收到停机指令，正在将缓冲池中剩余的 {} 条日志强行刷入数据库...", buffer.size());

        while (!buffer.isEmpty()) {
            List<TransactionLog> batchList = new ArrayList<>(BATCH_SIZE);
            buffer.drainTo(batchList, BATCH_SIZE);
            executeBatchInsert(batchList);
        }

        log.info("[TianShu Log] ✅ 停机日志刷新完成，允许安全退出！");
    }
}
