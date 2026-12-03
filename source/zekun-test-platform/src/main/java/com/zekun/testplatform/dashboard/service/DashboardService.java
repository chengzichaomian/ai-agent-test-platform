package com.zekun.testplatform.dashboard.service;

import com.zekun.testplatform.common.CaseResult;
import com.zekun.testplatform.dashboard.model.DashboardData;
import com.zekun.testplatform.defect.model.DefectStateMachine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 看板服务：只读聚合查询，全部通过 SQL 聚合完成，避免把明细拉到内存里再统计。
 */
@Service
public class DashboardService {

    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DashboardData load() {
        int featureCount = count("select count(1) from zk_feature");
        int caseTotal = count("select count(1) from zk_test_case");
        int caseApproved = count("select count(1) from zk_test_case where status = 'APPROVED'");
        int planCount = count("select count(1) from zk_test_plan");
        int executingPlans = count("select count(1) from zk_test_plan where status = 'RUNNING'");
        int executedCases = count("select count(1) from zk_plan_case where result in ('PASS', 'FAIL', 'BLOCK')");
        int passedCases = count("select count(1) from zk_plan_case where result = 'PASS'");
        double passRate = executedCases == 0 ? 0.0 : Math.round(passedCases * 1000.0 / executedCases) / 10.0;
        int defectTotal = count("select count(1) from zk_defect");
        int defectActive = count("select count(1) from zk_defect where state not in ('Closed', 'Rejected')");
        int blockerCount = count(
            "select count(1) from zk_defect where severity = 'Blocker' and state not in ('Closed', 'Rejected')");

        DashboardData.Overview overview = new DashboardData.Overview(featureCount, caseTotal, caseApproved,
            planCount, executingPlans, executedCases, passedCases, passRate, defectTotal, defectActive, blockerCount);

        List<DashboardData.FeatureCoverage> coverage = jdbc.query(
            "select f.name, count(c.id) total, "
                + "sum(case when c.status = 'APPROVED' then 1 else 0 end) approved, "
                + "sum(case when pc.result in ('PASS', 'FAIL', 'BLOCK') then 1 else 0 end) executed, "
                + "sum(case when pc.result = 'PASS' then 1 else 0 end) passed "
                + "from zk_feature f left join zk_test_case c on c.feature_id = f.id "
                + "left join zk_plan_case pc on pc.case_id = c.id "
                + "where f.type = 'FC' group by f.id, f.name having count(c.id) > 0 order by total desc",
            (rs, i) -> {
                int executed = rs.getInt("executed");
                int passed = rs.getInt("passed");
                double rate = executed == 0 ? 0.0 : Math.round(passed * 1000.0 / executed) / 10.0;
                return new DashboardData.FeatureCoverage(rs.getString(1), rs.getInt(2), rs.getInt(3), executed,
                    passed, rate);
            });

        List<DashboardData.StateCount> defectDistribution = new ArrayList<>();
        for (String state : DefectStateMachine.STATES) {
            int cnt = jdbc.queryForObject("select count(1) from zk_defect where state = ?", Integer.class, state);
            defectDistribution.add(new DashboardData.StateCount(state, cnt));
        }

        List<DashboardData.StateCount> caseStatus = jdbc.query(
            "select result, count(1) cnt from zk_plan_case group by result",
            (rs, i) -> new DashboardData.StateCount(rs.getString(1), rs.getInt(2)));
        List<DashboardData.StateCount> caseStatusDistribution = new ArrayList<>();
        for (CaseResult r : CaseResult.values()) {
            caseStatus.stream().filter(c -> r.name().equals(c.name())).findFirst()
                .ifPresentOrElse(caseStatusDistribution::add,
                    () -> caseStatusDistribution.add(new DashboardData.StateCount(r.name(), 0)));
        }

        List<DashboardData.RecentExecution> recent = jdbc.query(
            "select c.name, pc.owner, pc.result, pc.executed_at, pc.defect_no from zk_plan_case pc "
                + "join zk_test_case c on c.id = pc.case_id where pc.executed_at is not null "
                + "order by pc.executed_at desc limit 10",
            (rs, i) -> new DashboardData.RecentExecution(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)));

        return new DashboardData(overview, coverage, defectDistribution, caseStatusDistribution, recent);
    }

    private int count(String sql) {
        Integer value = jdbc.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }
}
