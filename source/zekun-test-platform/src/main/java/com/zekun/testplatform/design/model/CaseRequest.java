package com.zekun.testplatform.design.model;

import java.util.List;

/**
 * 用例新增 / 修改请求体。
 *
 * @param featureId 归属特性（必须是 FC 节点）
 * @param name 用例名称
 * @param priority 用例优先级 P0~P3
 * @param precondition 前置条件
 * @param steps 测试步骤
 */
public record CaseRequest(
    String featureId,
    String name,
    String priority,
    String precondition,
    List<StepRequest> steps) {

    public record StepRequest(String action, String expected) {
    }
}
