package com.zekun.testplatform.defect.model;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 缺陷状态机（显式定义，可单测、可审计）。
 *
 * <pre>
 * Open ─┬─> Accepted ─┬─> Regression Test ─┬─> Closed
 *       ├─> Rejected  │                     └─> Reopen ──> Accepted ...
 *       ├─> Deferred  └─> Rejected
 *       ├─> Closed
 *       └─> Fixed ──> Regression Test / Reopen
 * </pre>
 * 只允许表内定义的迁移，任何越权跳转都会被拒绝。
 */
public final class DefectStateMachine {

    public static final String OPEN = "Open";
    public static final String ACCEPTED = "Accepted";
    public static final String FIXED = "Fixed";
    public static final String REGRESSION_TEST = "Regression Test";
    public static final String REOPEN = "Reopen";
    public static final String REJECTED = "Rejected";
    public static final String DEFERRED = "Deferred";
    public static final String CLOSED = "Closed";

    /** 所有合法状态。 */
    public static final List<String> STATES = List.of(
        OPEN, ACCEPTED, FIXED, REGRESSION_TEST, REOPEN, REJECTED, DEFERRED, CLOSED);

    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
        OPEN, Set.of(ACCEPTED, FIXED, REJECTED, DEFERRED, CLOSED),
        ACCEPTED, Set.of(FIXED, REJECTED, DEFERRED),
        FIXED, Set.of(REGRESSION_TEST, REOPEN, CLOSED),
        REGRESSION_TEST, Set.of(CLOSED, REOPEN),
        REOPEN, Set.of(ACCEPTED, FIXED, CLOSED),
        REJECTED, Set.of(OPEN, CLOSED),
        DEFERRED, Set.of(OPEN, CLOSED),
        CLOSED, Set.of(REOPEN));

    private DefectStateMachine() {
    }

    public static boolean canTransit(String from, String to) {
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public static Set<String> nextStates(String from) {
        return TRANSITIONS.getOrDefault(from, Set.of());
    }

    /** 未关闭的缺陷视为活跃缺陷，需要进入看板与报告的风险项。 */
    public static boolean isActive(String state) {
        return !CLOSED.equals(state) && !REJECTED.equals(state);
    }
}
