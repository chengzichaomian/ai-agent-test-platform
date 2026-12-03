package com.zekun.testplatform.execute.model;

import jakarta.validation.constraints.NotBlank;

/**
 * 用例执行结果提交。
 *
 * @param result PASS / FAIL / BLOCK / NA
 * @param remark 执行备注或失败现象
 */
public record ExecSubmitRequest(
    @NotBlank(message = "不能为空") String result,
    String remark) {
}
