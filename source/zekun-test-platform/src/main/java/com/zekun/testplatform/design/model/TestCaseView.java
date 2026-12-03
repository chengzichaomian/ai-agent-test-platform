package com.zekun.testplatform.design.model;

import java.util.List;

/**
 * 用例详情。
 *
 * @param status DRAFT 草稿 / APPROVED 已评审通过
 */
public record TestCaseView(
    String id,
    String featureId,
    String featureName,
    String name,
    String priority,
    String status,
    String precondition,
    List<StepView> steps,
    String createdBy,
    String createdAt,
    String updatedAt) {

    public record StepView(int no, String action, String expected) {
    }
}
