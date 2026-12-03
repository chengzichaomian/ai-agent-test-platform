package com.zekun.testplatform.execute.model;

import java.util.List;

/**
 * 计划下的用例明细（执行视角）。
 *
 * @param result 执行结论名称：PASS / FAIL / BLOCK / NA / NOT_EXECUTED
 * @param defectNo 关联缺陷号，可为空
 */
public record PlanCaseView(
    String id,
    String caseId,
    String caseName,
    String featureName,
    String priority,
    String owner,
    String result,
    String remark,
    String executedBy,
    String executedAt,
    String defectNo) {

    /** 步骤级备注随用例一起展示。 */
    public record Detail(List<PlanCaseView> cases, Summary summary) {
    }

    public record Summary(String planId, String planName, String status, int caseTotal, int passed,
                          int failed, int blocked, int notExecuted, double passRate) {
    }
}
