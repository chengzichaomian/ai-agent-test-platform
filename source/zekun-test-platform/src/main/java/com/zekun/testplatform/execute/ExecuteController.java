package com.zekun.testplatform.execute;

import com.zekun.testplatform.common.ApiResponse;
import com.zekun.testplatform.execute.model.ExecSubmitRequest;
import com.zekun.testplatform.execute.model.PlanCaseView;
import com.zekun.testplatform.execute.model.PlanRequest;
import com.zekun.testplatform.execute.model.PlanView;
import com.zekun.testplatform.execute.service.CaseExecuteService;
import com.zekun.testplatform.execute.service.TestPlanService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 测试执行接口：计划管理、用例导入、执行人指派、结果提交。
 */
@RestController
@RequestMapping("/api/execute")
public class ExecuteController {

    private final TestPlanService testPlanService;
    private final CaseExecuteService caseExecuteService;

    public ExecuteController(TestPlanService testPlanService, CaseExecuteService caseExecuteService) {
        this.testPlanService = testPlanService;
        this.caseExecuteService = caseExecuteService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<PlanView>> plans() {
        return ApiResponse.ok(testPlanService.list());
    }

    @PostMapping("/plans")
    public ApiResponse<String> createPlan(@Valid @RequestBody PlanRequest request) {
        return ApiResponse.ok(testPlanService.create(request));
    }

    /** 请求体：{"caseIds": ["..."], "owner": "执行人"} */
    @PostMapping("/plans/{planId}/cases")
    public ApiResponse<Integer> importCases(@PathVariable String planId, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> caseIds = (List<String>) body.get("caseIds");
        String owner = (String) body.get("owner");
        return ApiResponse.ok(testPlanService.importCases(planId, caseIds, owner));
    }

    @GetMapping("/plans/{planId}/cases")
    public ApiResponse<PlanCaseView.Detail> planCases(@PathVariable String planId) {
        return ApiResponse.ok(caseExecuteService.detail(planId));
    }

    /** 请求体：{"owner": "执行人"} */
    @PostMapping("/plans/{planId}/cases/{planCaseId}/assign")
    public ApiResponse<Void> assign(@PathVariable String planId, @PathVariable String planCaseId,
                                    @RequestBody Map<String, String> body) {
        testPlanService.assign(planId, planCaseId, body.get("owner"));
        return ApiResponse.ok();
    }

    /** 提交执行结果；返回失败时自动生成的缺陷号（无则为 null）。 */
    @PostMapping("/plans/{planId}/cases/{planCaseId}/result")
    public ApiResponse<String> submit(@PathVariable String planId, @PathVariable String planCaseId,
                                      @Valid @RequestBody ExecSubmitRequest request) {
        return ApiResponse.ok(caseExecuteService.submit(planId, planCaseId, request));
    }

    @PostMapping("/plans/{planId}/close")
    public ApiResponse<Void> close(@PathVariable String planId) {
        testPlanService.close(planId);
        return ApiResponse.ok();
    }
}
