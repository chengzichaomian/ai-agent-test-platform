package com.zekun.testplatform.defect;

import com.zekun.testplatform.common.ApiResponse;
import com.zekun.testplatform.defect.model.DefectRequest;
import com.zekun.testplatform.defect.model.DefectStateMachine;
import com.zekun.testplatform.defect.model.DefectView;
import com.zekun.testplatform.defect.service.DefectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 缺陷管理接口：提单、查询、状态流转、状态机元数据。
 */
@RestController
@RequestMapping("/api/defects")
public class DefectController {

    private final DefectService defectService;

    public DefectController(DefectService defectService) {
        this.defectService = defectService;
    }

    @GetMapping
    public ApiResponse<List<DefectView>> list(@RequestParam(required = false) String state,
                                              @RequestParam(required = false) String severity) {
        return ApiResponse.ok(defectService.list(state, severity));
    }

    @GetMapping("/states")
    public ApiResponse<List<String>> states() {
        return ApiResponse.ok(DefectStateMachine.STATES);
    }

    @GetMapping("/{id}")
    public ApiResponse<DefectView> detail(@PathVariable String id) {
        return ApiResponse.ok(defectService.get(id));
    }

    @PostMapping
    public ApiResponse<String> create(@Valid @RequestBody DefectRequest request) {
        return ApiResponse.ok(defectService.create(request));
    }

    /** 请求体：{"targetState": "Fixed", "comment": "根因：空指针", "assignee": "Zekun"} */
    @PostMapping("/{id}/transit")
    public ApiResponse<Void> transit(@PathVariable String id, @RequestBody Map<String, String> body) {
        defectService.transit(id, body.get("targetState"), body.get("comment"), body.get("assignee"));
        return ApiResponse.ok();
    }
}
