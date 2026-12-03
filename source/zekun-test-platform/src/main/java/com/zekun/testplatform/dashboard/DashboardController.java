package com.zekun.testplatform.dashboard;

import com.zekun.testplatform.common.ApiResponse;
import com.zekun.testplatform.dashboard.model.DashboardData;
import com.zekun.testplatform.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 质量看板接口：前端首页一次性拉取。
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardData> dashboard() {
        return ApiResponse.ok(dashboardService.load());
    }
}
