package com.tianshu.admin.model;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 🌟 天枢 - 大盘响应实体
 */
@Data
public class DashboardResponse {
    private KpiDto kpis;
    private TimeseriesDto timeseries;
    private RankDto ranks;

    @Data
    public static class KpiDto {
        private long qps;
        private long maxQps;
        private double successRate;
        private long avgCost;
        private long blockedCount;
    }

    @Data
    public static class TimeseriesDto {
        private List<String> xAxisData;   // ['10:01', '10:02'...]
        private List<Long> totalData;     // [1500, 1600...]
        private List<Long> errorData;     // [10, 15...]
        private List<Long> avgCostData;   // [24, 25...]
    }

    @Data
    public static class RankDto {
        // [{apiCode: 'USER_LOGIN', totalCount: 45000}]
        private List<Map<String, Object>> topTraffic;
        // [{apiCode: 'BANK_PAY', avgCost: 2800}]
        private List<Map<String, Object>> slowestApi;
    }
}