package com.zekun.testplatform.common;

/**
 * 用例执行结论。DB 中存名称字符串，避免新人读到魔法数字。
 */
public enum CaseResult {
    NOT_EXECUTED("未执行"),
    PASS("通过"),
    FAIL("失败"),
    BLOCK("阻塞"),
    NA("不适用");

    private final String label;

    CaseResult(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CaseResult of(String value) {
        if (value == null || value.isBlank()) {
            return NOT_EXECUTED;
        }
        for (CaseResult r : values()) {
            if (r.name().equalsIgnoreCase(value)) {
                return r;
            }
        }
        throw new BizException("非法的执行结论：" + value);
    }

    /** 统计口径：通过、失败、阻塞视为“已执行”。 */
    public boolean isExecuted() {
        return this == PASS || this == FAIL || this == BLOCK;
    }
}
