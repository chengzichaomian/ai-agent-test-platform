package com.zekun.testplatform.report.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CaseResult;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.common.Ids;
import com.zekun.testplatform.defect.model.DefectStateMachine;
import com.zekun.testplatform.report.model.ReportView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 测试报告服务：按执行计划生成结论性报告，并持久化快照。
 *
 * <p>结论文案采用发布闸门规则：
 * 存在 Blocker 活跃缺陷或失败率为 0 时判 FAIL；
 * 存在失败用例 / 活跃缺陷但无 Blocker 时判 CONDITIONAL_PASS（有条件通过）；
 * 否则判 PASS。</p>
 */
@Service
public class ReportService {

    private final JdbcTemplate jdbc;

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public String generate(String planId) {
        List<Map<String, Object>> plans = jdbc.queryForList(
            "select name from zk_test_plan where id = ?", planId);
        if (plans.isEmpty()) {
            throw BizException.notFound("执行计划 " + planId);
        }
        String planName = (String) plans.get(0).get("name");

        List<ReportView.PlanCaseRow> allCases = jdbc.query(
            "select c.name, f.name, pc.owner, pc.result, pc.remark, pc.defect_no from zk_plan_case pc "
                + "join zk_test_case c on c.id = pc.case_id join zk_feature f on f.id = c.feature_id "
                + "where pc.plan_id = ? order by c.priority, c.name",
            (rs, i) -> new ReportView.PlanCaseRow(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5), rs.getString(6)), planId);

        List<ReportView.DefectRow> defects = jdbc.query(
            "select d.no, d.title, d.severity, d.state, c.name from zk_defect d "
                + "left join zk_test_case c on c.id = d.case_id where d.plan_id = ? order by d.no",
            (rs, i) -> new ReportView.DefectRow(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)), planId);

        int passed = count(allCases, CaseResult.PASS);
        int failed = count(allCases, CaseResult.FAIL);
        int blocked = count(allCases, CaseResult.BLOCK);
        int notExecuted = allCases.size() - passed - failed - blocked;
        int executed = passed + failed + blocked;
        double passRate = executed == 0 ? 0.0 : Math.round(passed * 1000.0 / executed) / 10.0;

        int active = (int) defects.stream()
            .filter(d -> DefectStateMachine.isActive(d.state())).count();
        boolean hasBlocker = defects.stream()
            .anyMatch(d -> "Blocker".equals(d.severity()) && DefectStateMachine.isActive(d.state()));
        String verdict = decide(executed, failed, blocked, active, hasBlocker);

        List<ReportView.PlanCaseRow> failedCases = allCases.stream()
            .filter(c -> CaseResult.FAIL.name().equals(c.result()) || CaseResult.BLOCK.name().equals(c.result()))
            .toList();

        String id = Ids.next();
        jdbc.update("insert into zk_test_report (id, plan_id, plan_name, verdict, case_total, passed, failed, "
                + "blocked, not_executed, pass_rate, defect_total, defect_active, generated_by, generated_at) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            id, planId, planName, verdict, allCases.size(), passed, failed, blocked, notExecuted, passRate,
            defects.size(), active, CurrentUser.name(), CurrentUser.now());

        return id;
    }

    private String decide(int executed, int failed, int blocked, int activeDefects, boolean hasBlocker) {
        if (executed == 0) {
            throw new BizException("计划尚未执行任何用例，无法生成报告");
        }
        if (hasBlocker || (failed == 0 && blocked > 0)) {
            return "FAIL";
        }
        if (failed > 0 || activeDefects > 0) {
            return "CONDITIONAL_PASS";
        }
        return "PASS";
    }

    private int count(List<ReportView.PlanCaseRow> cases, CaseResult result) {
        return (int) cases.stream().filter(c -> result.name().equals(c.result())).count();
    }

    public List<ReportView> list(String planId) {
        String sql = "select id from zk_test_report" + (planId == null ? "" : " where plan_id = ?")
            + " order by generated_at desc";
        List<String> ids = planId == null
            ? jdbc.queryForList(sql, String.class)
            : jdbc.queryForList(sql, String.class, planId);
        return ids.stream().map(this::get).toList();
    }

    public ReportView get(String id) {
        List<Map<String, Object>> rows = jdbc.queryForList("select * from zk_test_report where id = ?", id);
        if (rows.isEmpty()) {
            throw BizException.notFound("测试报告 " + id);
        }
        Map<String, Object> row = rows.get(0);
        String planId = (String) row.get("plan_id");
        List<ReportView.PlanCaseRow> failed = jdbc.query(
            "select c.name, f.name, pc.owner, pc.result, pc.remark, pc.defect_no from zk_plan_case pc "
                + "join zk_test_case c on c.id = pc.case_id join zk_feature f on f.id = c.feature_id "
                + "where pc.plan_id = ? and pc.result in ('FAIL', 'BLOCK') order by c.priority",
            (rs, i) -> new ReportView.PlanCaseRow(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5), rs.getString(6)), planId);
        List<ReportView.DefectRow> defects = jdbc.query(
            "select d.no, d.title, d.severity, d.state, c.name from zk_defect d "
                + "left join zk_test_case c on c.id = d.case_id where d.plan_id = ? order by d.no",
            (rs, i) -> new ReportView.DefectRow(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)), planId);
        return new ReportView(id, planId, (String) row.get("plan_name"), (String) row.get("verdict"),
            num(row, "case_total"), num(row, "passed"), num(row, "failed"), num(row, "blocked"),
            num(row, "not_executed"), ((Number) row.get("pass_rate")).doubleValue(),
            num(row, "defect_total"), num(row, "defect_active"), failed, defects,
            (String) row.get("generated_by"), (String) row.get("generated_at"));
    }

    private int num(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).intValue();
    }
}
