package com.zekun.testplatform.report.model;

import java.util.List;

/**
 * 测试报告快照（生成后落库，保证历史可追溯）。
 *
 * @param verdict PASS / CONDITIONAL_PASS / FAIL
 */
public record ReportView(
    String id,
    String planId,
    String planName,
    String verdict,
    int caseTotal,
    int passed,
    int failed,
    int blocked,
    int notExecuted,
    double passRate,
    int defectTotal,
    int defectActive,
    List<PlanCaseRow> failedCases,
    List<DefectRow> defects,
    String generatedBy,
    String generatedAt) {

    public record PlanCaseRow(String caseName, String featureName, String owner, String result, String remark,
                              String defectNo) {
    }

    public record DefectRow(String no, String title, String severity, String state, String caseName) {
    }
}
