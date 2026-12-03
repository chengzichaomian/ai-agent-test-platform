package com.zekun.testplatform.design.model;

import java.util.List;

/**
 * 特性树节点（一次性构建，不在视图层递归查询数据库）。
 */
public record FeatureNode(
    String id,
    String parentId,
    String name,
    String type,
    String owner,
    String description,
    List<FeatureNode> children,
    Stats stats) {

    /** 特性下的用例统计。 */
    public record Stats(int caseTotal, int caseApproved, int caseDraft) {
    }
}
