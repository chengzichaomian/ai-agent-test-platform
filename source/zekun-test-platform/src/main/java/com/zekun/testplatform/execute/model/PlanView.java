package com.zekun.testplatform.execute.model;

/**
 * 执行计划列表项。进度由 plan_case 明细实时聚合，不单独落表，避免数据不一致。
 */
public record PlanView(
    String id,
    String name,
    String owner,
    String startDate,
    String endDate,
    String status,
    int caseTotal,
    int passed,
    int failed,
    int blocked,
    int notExecuted,
    double passRate,
    String createdAt) {
}
