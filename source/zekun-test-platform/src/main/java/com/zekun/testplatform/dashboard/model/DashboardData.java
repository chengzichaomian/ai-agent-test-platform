package com.zekun.testplatform.dashboard.model;

import java.util.List;

/**
 * 看板数据：一次查询装配全局指标、特性覆盖、缺陷分布与最近执行流水。
 */
public record DashboardData(
    Overview overview,
    List<FeatureCoverage> featureCoverage,
    List<StateCount> defectDistribution,
    List<StateCount> caseStatusDistribution,
    List<RecentExecution> recentExecutions) {

    public record Overview(int featureCount, int caseTotal, int caseApproved, int planCount, int executingPlans,
                           int executedCases, int passedCases, double passRate, int defectTotal, int defectActive,
                           int blockerCount) {
    }

    public record FeatureCoverage(String featureName, int caseTotal, int approved, int executed, int passed,
                                  double passRate) {
    }

    public record StateCount(String name, int count) {
    }

    public record RecentExecution(String caseName, String owner, String result, String executedAt, String defectNo) {
    }
}
