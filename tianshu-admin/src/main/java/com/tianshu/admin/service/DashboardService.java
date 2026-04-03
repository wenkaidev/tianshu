package com.tianshu.admin.service;

import com.tianshu.admin.model.DashboardResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 🌟 天枢网关 - 实时大盘聚合引擎
 */
@Slf4j
@Service
public class DashboardService {

    private final StringRedisTemplate stringRedisTemplate;

    public DashboardService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 获取指定分钟数的大盘数据
     * @param minutes 前端传来的时间跨度 (如 15, 30, 60)
     */
    @SuppressWarnings("unchecked")
    public DashboardResponse getDashboardData(int minutes) {
        LocalDateTime now = LocalDateTime.now();
        List<String> timeBuckets = new ArrayList<>();
        List<String> xAxisData = new ArrayList<>();

        // 1. 生成时间切片轴 (从过去到现在)
        DateTimeFormatter keyFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
        DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("HH:mm");

        for (int i = minutes - 1; i >= 0; i--) {
            LocalDateTime targetTime = now.minusMinutes(i);
            timeBuckets.add(targetTime.format(keyFormatter));
            xAxisData.add(targetTime.format(displayFormatter));
        }

        // ==========================================
        // 🌟 2. 性能核武器：Redis Pipeline 批量拉取
        // 将 30 次网络往返，压缩为 1 次！
        // ==========================================
        List<Object> pipelineResults = stringRedisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            public <K, V> Object execute(RedisOperations<K, V> operations) throws DataAccessException {
                StringRedisTemplate template = (StringRedisTemplate) operations;
                for (String bucket : timeBuckets) {
                    // 获取这个分钟桶里的所有 Hash (接口级统计数据)
                    template.opsForHash().entries("tianshu:metrics:" + bucket);
                }
                return null;
            }
        });

        // ==========================================
        // 🧠 3. 内存聚合计算初始化
        // ==========================================
        DashboardResponse.TimeseriesDto timeseries = new DashboardResponse.TimeseriesDto();
        timeseries.setXAxisData(xAxisData);
        timeseries.setTotalData(new ArrayList<>(Collections.nCopies(minutes, 0L)));
        timeseries.setErrorData(new ArrayList<>(Collections.nCopies(minutes, 0L)));
        timeseries.setAvgCostData(new ArrayList<>(Collections.nCopies(minutes, 0L)));

        long globalTotal = 0, globalError = 0, globalCost = 0, globalBlocked = 0;
        long maxRequestsPerMinute = 0;

        // 临时存储每个接口的全局统计，用于算红黑榜
        Map<String, ApiStatTracker> apiStatsMap = new HashMap<>();

        // ==========================================
        // 🔬 4. 遍历解包与指标计算
        // ==========================================
        for (int i = 0; i < pipelineResults.size(); i++) {
            Map<String, String> hashEntries = (Map<String, String>) pipelineResults.get(i);
            long minuteTotal = 0, minuteError = 0, minuteCost = 0;

            if (hashEntries != null && !hashEntries.isEmpty()) {
                for (Map.Entry<String, String> entry : hashEntries.entrySet()) {
                    String[] parts = entry.getKey().split(":");
                    if (parts.length != 2) continue;

                    String apiCode = parts[0];
                    String metricType = parts[1];
                    long value = Long.parseLong(entry.getValue());

                    ApiStatTracker tracker = apiStatsMap.computeIfAbsent(apiCode, k -> new ApiStatTracker(apiCode));

                    // 分类聚合
                    if ("total".equals(metricType)) {
                        minuteTotal += value;
                        globalTotal += value;
                        tracker.totalCount += value;
                    } else if ("cost".equals(metricType)) {
                        minuteCost += value;
                        globalCost += value;
                        tracker.totalCost += value;
                    } else if ("BLOCKED".equals(metricType)) {
                        globalBlocked += value;
                    } else if (!"SUCCESS".equals(metricType) && !"CACHE_HIT".equals(metricType) && !"MOCK".equals(metricType)) {
                        // 🌟 把除了成功和缓存之外的所有状态都视为“异常” (TIMEOUT, ERROR, ROUTE_MISS 等)
                        minuteError += value;
                        globalError += value;
                    }
                }
            }

            // 填充时序图表的 Y 轴数据
            timeseries.getTotalData().set(i, minuteTotal);
            timeseries.getErrorData().set(i, minuteError);
            timeseries.getAvgCostData().set(i, minuteTotal > 0 ? (minuteCost / minuteTotal) : 0L);

            // 抓取最高峰值
            if (minuteTotal > maxRequestsPerMinute) {
                maxRequestsPerMinute = minuteTotal;
            }
        }

        // ==========================================
        // 📊 5. 组装最终响应数据
        // ==========================================
        DashboardResponse response = new DashboardResponse();
        response.setTimeseries(timeseries);

        // 5.1 计算顶部的 KPI 卡片
        DashboardResponse.KpiDto kpis = new DashboardResponse.KpiDto();
        // 实时 QPS：取最后一个时间桶（当前分钟）的数据除以 60，如果有延迟则取倒数第二个桶
        long currentQps = minutes > 0 ? (timeseries.getTotalData().get(minutes - 1) / 60) : 0;
        kpis.setQps(currentQps);
        kpis.setMaxQps(maxRequestsPerMinute / 60);
        kpis.setAvgCost(globalTotal > 0 ? (globalCost / globalTotal) : 0);
        kpis.setBlockedCount(globalBlocked);
        // 成功率计算并保留两位小数
        double successRate = globalTotal > 0 ? (1.0 - (double) globalError / globalTotal) * 100 : 100.0;
        kpis.setSuccessRate(Math.round(successRate * 100.0) / 100.0);

        response.setKpis(kpis);

        // 5.2 计算红黑榜单 (利用 Java Stream 排序取 Top 5)
        DashboardResponse.RankDto ranks = new DashboardResponse.RankDto();
        List<ApiStatTracker> allStats = new ArrayList<>(apiStatsMap.values());

        // 🔥 流量霸主榜
        ranks.setTopTraffic(allStats.stream()
                .sorted((a, b) -> Long.compare(b.totalCount, a.totalCount))
                .limit(5)
                .map(s -> Map.<String, Object>of("apiCode", s.apiCode, "totalCount", s.totalCount))
                .collect(Collectors.toList()));

        // 🐢 龟速接口榜 (必须被调用过才能算耗时)
        ranks.setSlowestApi(allStats.stream()
                .filter(s -> s.totalCount > 0)
                .peek(s -> s.avgCost = s.totalCost / s.totalCount)
                .sorted((a, b) -> Long.compare(b.avgCost, a.avgCost))
                .limit(5)
                .map(s -> Map.<String, Object>of("apiCode", s.apiCode, "avgCost", s.avgCost))
                .collect(Collectors.toList()));

        response.setRanks(ranks);

        return response;
    }

    /**
     * 内部类：接口统计追踪器
     */
    private static class ApiStatTracker {
        String apiCode;
        long totalCount = 0;
        long totalCost = 0;
        long avgCost = 0;

        ApiStatTracker(String apiCode) {
            this.apiCode = apiCode;
        }
    }
}