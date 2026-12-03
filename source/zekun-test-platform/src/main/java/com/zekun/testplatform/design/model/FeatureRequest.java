package com.zekun.testplatform.design.model;

import jakarta.validation.constraints.NotBlank;

/**
 * 特性（Feature）节点请求体。FD 为一级特性目录，FC 为二级功能点。
 */
public record FeatureRequest(
    @NotBlank(message = "不能为空") String name,
    String parentId,
    String owner,
    String description) {
}
