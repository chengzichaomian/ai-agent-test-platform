package com.zekun.testplatform.execute.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CaseResult;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.defect.service.DefectService;
import com.zekun.testplatform.execute.model.ExecSubmitRequest;
import com.zekun.testplatform.execute.model.PlanCaseView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 用例执行服务：查询计划明细、提交执行结果、自动联动缺陷。
 *
 * <p>执行结论为 FAIL 时，调用 {@link DefectService} 生成或复用缺陷单，
 * 并把缺陷号回写到执行记录上，保证“一次失败必有一条可追溯的缺陷”。</p>
 */
@Service
public class CaseExecuteService {

    private final JdbcTemplate jdbc;
    private final TestPlanService testPlanService;
    private final DefectService defectService;

    public CaseExecuteService(JdbcTemplate jdbc, TestPlanService testPlanService, DefectService defectService) {
        this.jdbc = jdbc;
        this.testPlanService = testPlanService;
        this.defectService = defectService;
    }

    public PlanCaseView.Detail detail(String planId) {
        List<PlanCaseView> cases = jdbc.query(
            "select pc.id, pc.case_id, pc.owner, pc.result, pc.remark, pc.executed_by, pc.executed_at, pc.defect_no, "
                + "c.name, c.priority, f.name as feature_name "
                + "from zk_plan_case pc "
                + "join zk_test_case c on c.id = pc.case_id "
                + "join zk_feature f on f.id = c.feature_id "
                + "where pc.plan_id = ? order by c.priority, c.name",
            (rs, i) -> new PlanCaseView(rs.getString(1), rs.getString(2), rs.getString(9), rs.getString(10),
                rs.getString(11), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6),
                rs.getString(7), rs.getString(8)),
            planId);
        int passed = count(cases, CaseResult.PASS);
        int failed = count(cases, CaseResult.FAIL);
        int blocked = count(cases, CaseResult.BLOCK);
        int notExecuted = cases.size() - passed - failed - blocked;
        int executed = passed + failed + blocked;
        double passRate = executed == 0 ? 0.0 : Math.round(passed * 1000.0 / executed) / 10.0;
        Map<String, Object> plan = jdbc.queryForMap("select name, status from zk_test_plan where id = ?", planId);
        return new PlanCaseView.Detail(cases, new PlanCaseView.Summary(planId, (String) plan.get("name"),
            (String) plan.get("status"), cases.size(), passed, failed, blocked, notExecuted, passRate));
    }

    private int count(List<PlanCaseView> cases, CaseResult result) {
        return (int) cases.stream().filter(c -> result.name().equals(c.result())).count();
    }

    /**
     * 提交执行结果。
     *
     * @return 失败时自动生成的缺陷号；非失败场景返回 null
     */
    @Transactional
    public String submit(String planId, String planCaseId, ExecSubmitRequest request) {
        testPlanService.requireRunning(planId);
        CaseResult result = CaseResult.of(request.result());
        if (result == CaseResult.NOT_EXECUTED) {
            throw new BizException("请选择实际的执行结论");
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select pc.case_id, c.name from zk_plan_case pc join zk_test_case c on c.id = pc.case_id "
                + "where pc.id = ? and pc.plan_id = ?", planCaseId, planId);
        if (rows.isEmpty()) {
            throw BizException.notFound("计划用例 " + planCaseId);
        }
        Map<String, Object> row = rows.get(0);
        String caseId = (String) row.get("case_id");

        String defectNo = null;
        if (result == CaseResult.FAIL) {
            defectNo = defectService.raiseIfAbsent(planId, planCaseId, caseId, (String) row.get("name"),
                request.remark());
        }
        jdbc.update("update zk_plan_case set result = ?, remark = ?, executed_by = ?, executed_at = ?, "
                + "defect_no = coalesce(?, defect_no) where id = ?",
            result.name(), request.remark(), CurrentUser.name(), CurrentUser.now(), defectNo, planCaseId);
        return defectNo;
    }
}
