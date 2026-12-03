package com.zekun.testplatform.defect.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 缺陷提交请求体。
 *
 * @param planCaseId 失败的计划用例 ID（可空，表示手工提单）
 * @param title 缺陷标题
 * @param severity 严重级别 Blocker / Major / Minor / Trivial
 */
public record DefectRequest(
    String planCaseId,
    @NotBlank(message = "不能为空") String title,
    @NotBlank(message = "不能为空") @Pattern(regexp = "Blocker|Major|Minor|Trivial", message = "只能是 Blocker/Major/Minor/Trivial")
    String severity,
    String description) {
}
