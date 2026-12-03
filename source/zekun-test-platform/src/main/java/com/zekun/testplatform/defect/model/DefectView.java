package com.zekun.testplatform.defect.model;

import java.util.List;
import java.util.Set;

/**
 * 缺陷视图。
 *
 * @param active 是否活跃（未关闭且未拒绝）
 * @param nextStates 当前状态允许流转到的状态集合
 * @param history 处理历史
 */
public record DefectView(
    String id,
    String no,
    String title,
    String severity,
    String state,
    String caseId,
    String caseName,
    String planId,
    String planCaseId,
    String assignee,
    String createdBy,
    String createdAt,
    String updatedAt,
    boolean active,
    Set<String> nextStates,
    List<History> history) {

    public record History(String fromState, String toState, String operator, String comment, String createdAt) {
    }
}
