package com.zekun.testplatform.design;

import com.zekun.testplatform.common.ApiResponse;
import com.zekun.testplatform.design.model.CaseRequest;
import com.zekun.testplatform.design.model.FeatureNode;
import com.zekun.testplatform.design.model.FeatureRequest;
import com.zekun.testplatform.design.model.TestCaseView;
import com.zekun.testplatform.design.service.FeatureService;
import com.zekun.testplatform.design.service.TestCaseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 测试设计接口：特性树、用例 CRUD、用例评审。
 */
@RestController
@RequestMapping("/api/design")
public class DesignController {

    private final FeatureService featureService;
    private final TestCaseService testCaseService;

    public DesignController(FeatureService featureService, TestCaseService testCaseService) {
        this.featureService = featureService;
        this.testCaseService = testCaseService;
    }

    @GetMapping("/features")
    public ApiResponse<List<FeatureNode>> features() {
        return ApiResponse.ok(featureService.tree());
    }

    @PostMapping("/features")
    public ApiResponse<String> createFeature(@Valid @RequestBody FeatureRequest request) {
        return ApiResponse.ok(featureService.create(request));
    }

    @DeleteMapping("/features/{id}")
    public ApiResponse<Void> deleteFeature(@PathVariable String id) {
        featureService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/features/{featureId}/cases")
    public ApiResponse<List<TestCaseView>> cases(@PathVariable String featureId) {
        return ApiResponse.ok(testCaseService.listByFeature(featureId));
    }

    @GetMapping("/cases/{id}")
    public ApiResponse<TestCaseView> caseDetail(@PathVariable String id) {
        return ApiResponse.ok(testCaseService.get(id));
    }

    @PostMapping("/cases")
    public ApiResponse<String> createCase(@RequestBody CaseRequest request) {
        return ApiResponse.ok(testCaseService.create(request));
    }

    @PutMapping("/cases/{id}")
    public ApiResponse<Void> updateCase(@PathVariable String id, @RequestBody CaseRequest request) {
        testCaseService.update(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/cases/{id}")
    public ApiResponse<Void> deleteCase(@PathVariable String id) {
        testCaseService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/cases/{id}/approve")
    public ApiResponse<Void> approveCase(@PathVariable String id) {
        testCaseService.approve(id);
        return ApiResponse.ok();
    }
}
