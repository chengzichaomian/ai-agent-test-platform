package com.zekun.testplatform.defect.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.common.Ids;
import com.zekun.testplatform.defect.model.DefectRequest;
import com.zekun.testplatform.defect.model.DefectStateMachine;
import com.zekun.testplatform.defect.model.DefectView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 缺陷服务：提单、状态流转（严格走状态机）、缺陷与用例/计划的关联查询。
 */
@Service
public class DefectService {

    private final JdbcTemplate jdbc;

    public DefectService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DefectView> list(String state, String severity) {
        StringBuilder sql = new StringBuilder("select id from zk_defect where 1 = 1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (state != null && !state.isBlank()) {
            sql.append(" and state = ?");
            args.add(state);
        }
        if (severity != null && !severity.isBlank()) {
            sql.append(" and severity = ?");
            args.add(severity);
        }
        sql.append(" order by created_at desc");
        List<String> ids = jdbc.queryForList(sql.toString(), String.class, args.toArray());
        return ids.stream().map(this::get).toList();
    }

    public DefectView get(String id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select d.*, c.name as case_name from zk_defect d left join zk_test_case c on c.id = d.case_id "
                + "where d.id = ?", id);
        if (rows.isEmpty()) {
            throw BizException.notFound("缺陷 " + id);
        }
        Map<String, Object> row = rows.get(0);
        String state = (String) row.get("state");
        List<DefectView.History> history = jdbc.query(
            "select from_state, to_state, operator, comment, created_at from zk_defect_history "
                + "where defect_id = ? order by created_at",
            (rs, i) -> new DefectView.History(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)), id);
        return new DefectView(id, (String) row.get("no"), (String) row.get("title"),
            (String) row.get("severity"), state, (String) row.get("case_id"), (String) row.get("case_name"),
            (String) row.get("plan_id"), (String) row.get("plan_case_id"), (String) row.get("assignee"),
            (String) row.get("created_by"), (String) row.get("created_at"), (String) row.get("updated_at"),
            DefectStateMachine.isActive(state), DefectStateMachine.nextStates(state), history);
    }

    /** 手工提单（不来自执行失败）。 */
    @Transactional
    public String create(DefectRequest request) {
        String no = nextNo();
        String id = Ids.next();
        String now = CurrentUser.now();
        jdbc.update("insert into zk_defect (id, no, title, severity, state, case_id, plan_id, plan_case_id, "
                + "assignee, description, created_by, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            id, no, request.title().trim(), request.severity(), DefectStateMachine.OPEN,
            resolveCaseId(request.planCaseId()), resolvePlanId(request.planCaseId()), request.planCaseId(),
            null, request.description(), CurrentUser.name(), now, now);
        jdbc.update("insert into zk_defect_history (defect_id, from_state, to_state, operator, comment, created_at) "
            + "values (?, ?, ?, ?, ?, ?)", id, null, DefectStateMachine.OPEN, CurrentUser.name(), "提交缺陷", now);
        return id;
    }

    /**
     * 执行失败联动提单：同一计划用例已有未关闭缺陷时复用，不重复开单。
     *
     * @return 缺陷号
     */
    @Transactional
    public String raiseIfAbsent(String planId, String planCaseId, String caseId, String caseName, String remark) {
        List<Map<String, Object>> existing = jdbc.queryForList(
            "select no, state from zk_defect where plan_case_id = ? order by created_at desc", planCaseId);
        for (Map<String, Object> row : existing) {
            if (DefectStateMachine.isActive((String) row.get("state"))) {
                return (String) row.get("no");
            }
        }
        String no = nextNo();
        String id = Ids.next();
        String now = CurrentUser.now();
        jdbc.update("insert into zk_defect (id, no, title, severity, state, case_id, plan_id, plan_case_id, "
                + "assignee, description, created_by, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            id, no, "[执行失败] " + caseName, "Major", DefectStateMachine.OPEN, caseId, planId, planCaseId,
            null, remark, CurrentUser.name(), now, now);
        jdbc.update("insert into zk_defect_history (defect_id, from_state, to_state, operator, comment, created_at) "
            + "values (?, ?, ?, ?, ?, ?)", id, null, DefectStateMachine.OPEN, CurrentUser.name(),
            "用例执行失败自动提单", now);
        return no;
    }

    /**
     * 状态流转：先做状态机校验，再落库并写入处理历史。
     */
    @Transactional
    public void transit(String id, String targetState, String comment, String assignee) {
        DefectView current = get(id);
        if (!DefectStateMachine.canTransit(current.state(), targetState)) {
            throw new BizException("缺陷 " + current.no() + " 不能从 " + current.state() + " 流转到 " + targetState
                + "，当前允许： " + String.join(" / ", current.nextStates().stream().sorted().toList()));
        }
        String now = CurrentUser.now();
        jdbc.update("update zk_defect set state = ?, assignee = coalesce(?, assignee), updated_at = ? where id = ?",
            targetState, assignee, now, id);
        jdbc.update("insert into zk_defect_history (defect_id, from_state, to_state, operator, comment, created_at) "
            + "values (?, ?, ?, ?, ?, ?)", id, current.state(), targetState, CurrentUser.name(), comment, now);
    }

    private String resolveCaseId(String planCaseId) {
        if (planCaseId == null || planCaseId.isBlank()) {
            return null;
        }
        List<String> ids = jdbc.queryForList(
            "select case_id from zk_plan_case where id = ?", String.class, planCaseId);
        if (ids.isEmpty()) {
            throw BizException.notFound("计划用例 " + planCaseId);
        }
        return ids.get(0);
    }

    private String resolvePlanId(String planCaseId) {
        if (planCaseId == null || planCaseId.isBlank()) {
            return null;
        }
        List<String> ids = jdbc.queryForList(
            "select plan_id from zk_plan_case where id = ?", String.class, planCaseId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    /** 缺陷号规则：ZK-0001 递增。 */
    private String nextNo() {
        Integer max = jdbc.queryForObject("select coalesce(max(cast(substring(no, 4) as int)), 0) from zk_defect",
            Integer.class);
        return "ZK-" + String.format("%04d", (max == null ? 0 : max) + 1);
    }
}
