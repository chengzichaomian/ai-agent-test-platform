package com.zekun.testplatform.execute.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CaseResult;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.common.Ids;
import com.zekun.testplatform.execute.model.PlanRequest;
import com.zekun.testplatform.execute.model.PlanView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 执行计划服务：创建/关闭计划、从设计侧导入用例、指派执行人。
 */
@Service
public class TestPlanService {

    /** 计划状态。 */
    public static final String RUNNING = "RUNNING";
    public static final String CLOSED = "CLOSED";

    private final JdbcTemplate jdbc;

    public TestPlanService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PlanView> list() {
        List<Map<String, Object>> plans = jdbc.queryForList("select * from zk_test_plan order by created_at desc");
        List<PlanView> views = new ArrayList<>(plans.size());
        for (Map<String, Object> plan : plans) {
            String id = (String) plan.get("id");
            int[] counts = counts(id);
            views.add(new PlanView(id, (String) plan.get("name"), (String) plan.get("owner"),
                (String) plan.get("start_date"), (String) plan.get("end_date"), (String) plan.get("status"),
                counts[0], counts[1], counts[2], counts[3], counts[4], passRate(counts),
                (String) plan.get("created_at")));
        }
        return views;
    }

    public PlanView get(String id) {
        return list().stream().filter(p -> p.id().equals(id)).findFirst()
            .orElseThrow(() -> BizException.notFound("执行计划 " + id));
    }

    /** 统计顺序：0 总数 / 1 通过 / 2 失败 / 3 阻塞 / 4 未执行。 */
    private int[] counts(String planId) {
        int[] counts = new int[5];
        jdbc.query("select result, count(1) cnt from zk_plan_case where plan_id = ? group by result", rs -> {
            counts[0] += rs.getInt("cnt");
            switch (safe(rs.getString("result"))) {
                case PASS -> counts[1] += rs.getInt("cnt");
                case FAIL -> counts[2] += rs.getInt("cnt");
                case BLOCK -> counts[3] += rs.getInt("cnt");
                default -> counts[4] += rs.getInt("cnt");
            }
        }, planId);
        return counts;
    }

    private CaseResult safe(String value) {
        try {
            return CaseResult.of(value);
        } catch (BizException ex) {
            return CaseResult.NOT_EXECUTED;
        }
    }

    private double passRate(int[] counts) {
        int executed = counts[1] + counts[2] + counts[3];
        return executed == 0 ? 0.0 : Math.round(counts[1] * 1000.0 / executed) / 10.0;
    }

    @Transactional
    public String create(PlanRequest request) {
        if (request.endDate().compareTo(request.startDate()) < 0) {
            throw new BizException("结束日期不能早于开始日期");
        }
        String id = Ids.next();
        jdbc.update("insert into zk_test_plan (id, name, owner, start_date, end_date, status, created_by, created_at) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?)",
            id, request.name().trim(), orDefault(request.owner()), request.startDate(), request.endDate(),
            RUNNING, CurrentUser.name(), CurrentUser.now());
        return id;
    }

    /**
     * 把设计库中的用例导入计划。
     *
     * <p>业务规则：只允许导入“已评审通过”的用例；重复导入自动去重，不报错。</p>
     *
     * @return 实际新增的用例数量
     */
    @Transactional
    public int importCases(String planId, List<String> caseIds, String owner) {
        requireRunning(planId);
        if (caseIds == null || caseIds.isEmpty()) {
            throw new BizException("请选择要导入的用例");
        }
        int imported = 0;
        for (String caseId : caseIds) {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "select name, status from zk_test_case where id = ?", caseId);
            if (rows.isEmpty()) {
                throw BizException.notFound("用例 " + caseId);
            }
            if (!"APPROVED".equals(rows.get(0).get("status"))) {
                throw new BizException("用例《" + rows.get(0).get("name") + "》尚未评审通过，不能进入执行");
            }
            Integer exists = jdbc.queryForObject(
                "select count(1) from zk_plan_case where plan_id = ? and case_id = ?", Integer.class, planId, caseId);
            if (exists != null && exists > 0) {
                continue;
            }
            jdbc.update("insert into zk_plan_case (id, plan_id, case_id, owner, result, remark, executed_by, executed_at) "
                    + "values (?, ?, ?, ?, ?, ?, ?, ?)",
                Ids.next(), planId, caseId, orDefault(owner), CaseResult.NOT_EXECUTED.name(), null, null, null);
            imported++;
        }
        if (imported == 0) {
            throw new BizException("所选用例均已在本计划中");
        }
        return imported;
    }

    /** 指派执行人。 */
    @Transactional
    public void assign(String planId, String planCaseId, String owner) {
        requireRunning(planId);
        if (owner == null || owner.isBlank()) {
            throw new BizException("执行人不能为空");
        }
        int updated = jdbc.update("update zk_plan_case set owner = ? where id = ? and plan_id = ?",
            owner, planCaseId, planId);
        if (updated == 0) {
            throw BizException.notFound("计划用例 " + planCaseId);
        }
    }

    /** 关闭计划：关闭后不可再导入用例或提交结果。 */
    @Transactional
    public void close(String planId) {
        int updated = jdbc.update("update zk_test_plan set status = ? where id = ?", CLOSED, planId);
        if (updated == 0) {
            throw BizException.notFound("执行计划 " + planId);
        }
    }

    /** 供执行服务复用：计划必须存在且处于进行中。 */
    public void requireRunning(String planId) {
        List<String> status = jdbc.queryForList("select status from zk_test_plan where id = ?", String.class, planId);
        if (status.isEmpty()) {
            throw BizException.notFound("执行计划 " + planId);
        }
        if (!RUNNING.equals(status.get(0))) {
            throw new BizException("计划已关闭，不允许继续操作");
        }
    }

    private String orDefault(String owner) {
        return owner == null || owner.isBlank() ? CurrentUser.name() : owner;
    }
}
