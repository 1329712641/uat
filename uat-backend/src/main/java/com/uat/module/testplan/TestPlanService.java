package com.uat.module.testplan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.common.util.BeanCopyUtil;
import com.uat.module.testcase.TestCaseMapper;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testplan.dto.CreateTestPlanRequest;
import com.uat.module.testplan.dto.TestExecutionVO;
import com.uat.module.testplan.dto.TestPlanVO;
import com.uat.module.testplan.dto.UpdateExecutionRequest;
import com.uat.module.testplan.entity.TestExecution;
import com.uat.module.testplan.entity.TestPlan;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TestPlanService {

    private final TestPlanMapper testPlanMapper;
    private final TestExecutionMapper testExecutionMapper;
    private final TestCaseMapper testCaseMapper;

    @Transactional
    public TestPlanVO create(Long projectId, CreateTestPlanRequest request, Long userId) {
        if (request.getTestCaseIds() == null || request.getTestCaseIds().isEmpty()) {
            throw new BizException("test cases are required");
        }
        TestPlan plan = new TestPlan();
        plan.setProjectId(projectId);
        plan.setName(request.getName());
        plan.setDescription(request.getDescription());
        plan.setAssigneeId(request.getAssigneeId());
        plan.setStatus("PENDING");
        plan.setStartDate(request.getStartDate());
        plan.setEndDate(request.getEndDate());
        plan.setCreatedBy(userId);
        testPlanMapper.insert(plan);

        for (Long testCaseId : request.getTestCaseIds()) {
            TestCase testCase = testCaseMapper.selectById(testCaseId);
            if (testCase == null || !projectId.equals(testCase.getProjectId())) {
                throw new BizException("test case does not belong to project");
            }
            TestExecution execution = new TestExecution();
            execution.setTestPlanId(plan.getId());
            execution.setTestCaseId(testCaseId);
            execution.setResult("PENDING");
            testExecutionMapper.insert(execution);
        }
        return enrich(plan);
    }

    public PageResult<TestPlanVO> list(Long projectId, int page, int size) {
        Page<TestPlan> entityPage = testPlanMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<TestPlan>().eq(TestPlan::getProjectId, projectId).orderByDesc(TestPlan::getId));
        Page<TestPlanVO> voPage = Page.of(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(entityPage.getRecords().stream().map(this::enrich).toList());
        return PageResult.of(voPage);
    }

    public TestPlanVO get(Long planId) {
        TestPlan plan = testPlanMapper.selectById(planId);
        if (plan == null) {
            throw new BizException("test plan not found");
        }
        return enrich(plan);
    }

    public List<TestExecutionVO> getExecutions(Long planId) {
        return testExecutionMapper.selectList(new LambdaQueryWrapper<TestExecution>()
                        .eq(TestExecution::getTestPlanId, planId)
                        .orderByAsc(TestExecution::getId))
                .stream()
                .map(this::toExecutionVO)
                .toList();
    }

    @Transactional
    public TestExecutionVO updateExecution(Long executionId, UpdateExecutionRequest request, Long userId) {
        TestExecution execution = testExecutionMapper.selectById(executionId);
        if (execution == null) {
            throw new BizException("execution not found");
        }
        if (!List.of("PASS", "FAIL", "BLOCKED", "SKIP", "PENDING").contains(request.getResult())) {
            throw new BizException("invalid execution result");
        }
        execution.setResult(request.getResult());
        execution.setRemark(request.getRemark());
        execution.setAttachmentPath(request.getAttachmentPath());
        execution.setExecutedBy(userId);
        execution.setExecutedAt(LocalDateTime.now());
        testExecutionMapper.updateById(execution);
        syncPlanStatus(execution.getTestPlanId());
        return toExecutionVO(execution);
    }

    private void syncPlanStatus(Long planId) {
        TestPlan plan = testPlanMapper.selectById(planId);
        if (plan == null) {
            return;
        }
        List<TestExecution> executions = testExecutionMapper.selectList(new LambdaQueryWrapper<TestExecution>()
                .eq(TestExecution::getTestPlanId, planId));
        boolean allDone = executions.stream().allMatch(item -> !"PENDING".equals(item.getResult()));
        boolean anyDone = executions.stream().anyMatch(item -> !"PENDING".equals(item.getResult()));
        if (allDone) {
            plan.setStatus("COMPLETED");
        } else if (anyDone) {
            plan.setStatus("RUNNING");
        } else {
            plan.setStatus("PENDING");
        }
        testPlanMapper.updateById(plan);
    }

    private TestPlanVO enrich(TestPlan plan) {
        TestPlanVO vo = BeanCopyUtil.copy(plan, TestPlanVO.class);
        List<TestExecution> executions = testExecutionMapper.selectList(
                new LambdaQueryWrapper<TestExecution>().eq(TestExecution::getTestPlanId, plan.getId()));
        vo.setTotalCount(executions.size());
        vo.setExecutedCount(executions.stream().filter(item -> !"PENDING".equals(item.getResult())).count());
        vo.setPassCount(executions.stream().filter(item -> "PASS".equals(item.getResult())).count());
        vo.setFailCount(executions.stream().filter(item -> "FAIL".equals(item.getResult())).count());
        return vo;
    }

    private TestExecutionVO toExecutionVO(TestExecution execution) {
        TestExecutionVO vo = BeanCopyUtil.copy(execution, TestExecutionVO.class);
        TestCase testCase = testCaseMapper.selectById(execution.getTestCaseId());
        if (testCase != null) {
            vo.setModuleName(testCase.getModuleName());
            vo.setTestCaseTitle(testCase.getTitle());
            vo.setSteps(testCase.getSteps());
            vo.setExpectedResult(testCase.getExpectedResult());
            vo.setPriority(testCase.getPriority());
        }
        return vo;
    }
}
