package com.zekun.testplatform.design.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.common.Ids;
import com.zekun.testplatform.design.model.CaseRequest;
import com.zekun.testplatform.design.model.TestCaseView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 用例服务：用例与步骤的增删改查、评审状态流转。
 */
@Service
public class TestCaseService {

    private final JdbcTemplate jdbc;
    private final FeatureService featureService;

    public TestCaseService(JdbcTemplate jdbc, FeatureService featureService) {
        this.jdbc = jdbc;
        this.featureService = featureService;
    }

    public List<TestCaseView> listByFeature(String featureId) {
        List<String> ids = jdbc.queryForList(
            "select id from zk_test_case where feature_id = ? order by priority, created_at", String.class, featureId);
        List<TestCaseView> result = new ArrayList<>(ids.size());
        for (String id : ids) {
            result.add(get(id));
        }
        return result;
    }

    public TestCaseView get(String id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select * from zk_test_case where id = ?", id);
        if (rows.isEmpty()) {
            throw BizException.notFound("用例 " + id);
        }
        Map<String, Object> row = rows.get(0);
        String featureId = (String) row.get("feature_id");
        return new TestCaseView(
            id,
            featureId,
            featureService.nameOf(featureId),
            (String) row.get("name"),
            (String) row.get("priority"),
            (String) row.get("status"),
            (String) row.get("precondition"),
            stepsOf(id),
            (String) row.get("created_by"),
            (String) row.get("created_at"),
            (String) row.get("updated_at"));
    }

    private List<TestCaseView.StepView> stepsOf(String caseId) {
        return jdbc.query("select step_no, action, expected from zk_case_step where case_id = ? order by step_no",
            (rs, i) -> new TestCaseView.StepView(rs.getInt(1), rs.getString(2), rs.getString(3)), caseId);
    }

    /** 新增用例：写入用例主体 + 步骤，初始状态为草稿。 */
    @Transactional
    public String create(CaseRequest request) {
        validate(request);
        String id = Ids.next();
        String now = CurrentUser.now();
        jdbc.update("insert into zk_test_case (id, feature_id, name, priority, status, precondition, "
                + "created_by, created_at, updated_at) values (?, ?, ?, ?, 'DRAFT', ?, ?, ?, ?)",
            id, request.featureId(), request.name().trim(), normalizePriority(request.priority()),
            request.precondition(), CurrentUser.name(), now, now);
        insertSteps(id, request);
        return id;
    }

    /** 修改用例：已评审通过的用例再次修改会退回草稿，需要重新评审。 */
    @Transactional
    public void update(String id, CaseRequest request) {
        validate(request);
        get(id);
        jdbc.update("update zk_test_case set name = ?, priority = ?, precondition = ?, status = 'DRAFT', "
                + "updated_at = ? where id = ?",
            request.name().trim(), normalizePriority(request.priority()), request.precondition(),
            CurrentUser.now(), id);
        jdbc.update("delete from zk_case_step where case_id = ?", id);
        insertSteps(id, request);
    }

    @Transactional
    public void delete(String id) {
        get(id);
        jdbc.update("delete from zk_case_step where case_id = ?", id);
        jdbc.update("delete from zk_test_case where id = ?", id);
    }

    /** 评审通过：草稿 -> 已评审。 */
    @Transactional
    public void approve(String id) {
        get(id);
        jdbc.update("update zk_test_case set status = 'APPROVED', updated_at = ? where id = ?",
            CurrentUser.now(), id);
    }

    private void validate(CaseRequest request) {
        if (request.featureId() == null || request.featureId().isBlank()) {
            throw new BizException("用例必须归属到 FC 特性节点");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new BizException("用例名称不能为空");
        }
        if (request.steps() == null || request.steps().isEmpty()) {
            throw new BizException("用例至少需要一个测试步骤");
        }
        String type = featureService.typeOf(request.featureId());
        if (type == null) {
            throw BizException.notFound("特性");
        }
        if (!"FC".equals(type)) {
            throw new BizException("用例只能挂在 FC 特性节点下，请选择二级特性");
        }
    }

    private String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return "P2";
        }
        if (!List.of("P0", "P1", "P2", "P3").contains(priority)) {
            throw new BizException("优先级只能是 P0 / P1 / P2 / P3");
        }
        return priority;
    }

    private void insertSteps(String caseId, CaseRequest request) {
        int no = 1;
        for (CaseRequest.StepRequest step : request.steps()) {
            KeyHolder keys = new GeneratedKeyHolder();
            int stepNo = no++;
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                    "insert into zk_case_step (case_id, step_no, action, expected) values (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, caseId);
                ps.setInt(2, stepNo);
                ps.setString(3, step.action());
                ps.setString(4, step.expected());
                return ps;
            }, keys);
        }
    }
}
