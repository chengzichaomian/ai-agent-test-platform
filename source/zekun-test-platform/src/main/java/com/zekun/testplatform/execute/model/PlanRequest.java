package com.zekun.testplatform.execute.model;

import jakarta.validation.constraints.NotBlank;

/**
 * 执行计划请求体。
 */
public record PlanRequest(
    @NotBlank(message = "不能为空") String name,
    String owner,
    @NotBlank(message = "不能为空") String startDate,
    @NotBlank(message = "不能为空") String endDate) {
}
