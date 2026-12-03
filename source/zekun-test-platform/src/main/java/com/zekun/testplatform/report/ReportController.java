package com.zekun.testplatform.report;

import com.zekun.testplatform.common.ApiResponse;
import com.zekun.testplatform.report.model.ReportView;
import com.zekun.testplatform.report.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 测试报告接口。
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/plans/{planId}")
    public ApiResponse<String> generate(@PathVariable String planId) {
        return ApiResponse.ok(reportService.generate(planId));
    }

    @GetMapping
    public ApiResponse<List<ReportView>> list(@RequestParam(required = false) String planId) {
        return ApiResponse.ok(reportService.list(planId));
    }

    @GetMapping("/{id}")
    public ApiResponse<ReportView> detail(@PathVariable String id) {
        return ApiResponse.ok(reportService.get(id));
    }
}
