package com.tianshu.admin.controller;

import com.tianshu.admin.model.DashboardResponse;
import com.tianshu.admin.service.DashboardService;
import com.tianshu.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 🌟 天枢网关 - 监控大盘管控层
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 拉取实时大盘数据
     * @param minutes 时间跨度，默认查最近 30 分钟
     */
    @GetMapping("/realtime")
    public Result<DashboardResponse> getRealtimeDashboard(@RequestParam(defaultValue = "30") int minutes) {
        // 防止恶意传入极大的分钟数把 Redis 内存拉爆
        if (minutes <= 0 || minutes > 1440) {
            minutes = 30;
        }
        return Result.success(dashboardService.getDashboardData(minutes));
    }
}