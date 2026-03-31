package com.uat.module.testplan;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.testplan.dto.CreateTestPlanRequest;
import com.uat.module.testplan.dto.TestExecutionVO;
import com.uat.module.testplan.dto.TestPlanVO;
import com.uat.module.testplan.dto.UpdateExecutionRequest;
import com.uat.security.SecurityUtil;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/test-plans")
@RequiredArgsConstructor
public class TestPlanController {

    private final TestPlanService testPlanService;

    @PostMapping
    public Result<TestPlanVO> create(@PathVariable Long projectId, @Valid @RequestBody CreateTestPlanRequest request) {
        return Result.ok(testPlanService.create(projectId, request, SecurityUtil.currentUser().userId()));
    }

    @GetMapping
    public Result<PageResult<TestPlanVO>> list(@PathVariable Long projectId,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.ok(testPlanService.list(projectId, page, size));
    }

    @GetMapping("/{planId}")
    public Result<TestPlanVO> get(@PathVariable Long planId) {
        return Result.ok(testPlanService.get(planId));
    }

    @GetMapping("/{planId}/executions")
    public Result<List<TestExecutionVO>> executions(@PathVariable Long planId) {
        return Result.ok(testPlanService.getExecutions(planId));
    }

    @PutMapping("/{planId}/executions/{executionId}")
    public Result<TestExecutionVO> updateExecution(@PathVariable Long executionId,
                                                   @Valid @RequestBody UpdateExecutionRequest request) {
        return Result.ok(testPlanService.updateExecution(executionId, request, SecurityUtil.currentUser().userId()));
    }
}
