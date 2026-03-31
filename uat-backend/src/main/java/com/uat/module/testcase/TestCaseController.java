package com.uat.module.testcase;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.testcase.dto.BatchImportRequest;
import com.uat.module.testcase.dto.CreateTestCaseRequest;
import com.uat.module.testcase.dto.TestCaseVO;
import com.uat.module.testcase.dto.UpdateTestCaseRequest;
import com.uat.module.testcase.entity.TestCaseVersion;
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
@RequestMapping("/api/projects/{projectId}/test-cases")
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService testCaseService;

    @PostMapping
    public Result<TestCaseVO> create(@PathVariable Long projectId, @Valid @RequestBody CreateTestCaseRequest request) {
        return Result.ok(testCaseService.create(projectId, request, SecurityUtil.currentUser().userId()));
    }

    @PostMapping("/batch-import")
    public Result<List<TestCaseVO>> batchImport(@PathVariable Long projectId, @RequestBody BatchImportRequest request) {
        return Result.ok(testCaseService.batchCreate(projectId, request.getCases(), SecurityUtil.currentUser().userId()));
    }

    @GetMapping
    public Result<PageResult<TestCaseVO>> list(@PathVariable Long projectId,
                                               @RequestParam(required = false) String moduleName,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.ok(testCaseService.list(projectId, moduleName, status, keyword, page, size));
    }

    @GetMapping("/modules")
    public Result<List<String>> modules(@PathVariable Long projectId) {
        return Result.ok(testCaseService.getModules(projectId));
    }

    @GetMapping("/{caseId}")
    public Result<TestCaseVO> get(@PathVariable Long caseId) {
        return Result.ok(testCaseService.get(caseId));
    }

    @PutMapping("/{caseId}")
    public Result<TestCaseVO> update(@PathVariable Long caseId, @RequestBody UpdateTestCaseRequest request) {
        return Result.ok(testCaseService.update(caseId, request, SecurityUtil.currentUser().userId()));
    }

    @GetMapping("/{caseId}/versions")
    public Result<List<TestCaseVersion>> versions(@PathVariable Long caseId) {
        return Result.ok(testCaseService.getVersionHistory(caseId));
    }

    @PostMapping("/{caseId}/copy-to/{targetProjectId}")
    public Result<TestCaseVO> copyToProject(@PathVariable Long caseId, @PathVariable Long targetProjectId) {
        return Result.ok(testCaseService.copyToProject(caseId, targetProjectId, SecurityUtil.currentUser().userId()));
    }
}
