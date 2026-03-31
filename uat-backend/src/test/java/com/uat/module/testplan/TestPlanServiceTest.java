package com.uat.module.testplan;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.uat.common.exception.BizException;
import com.uat.module.testcase.TestCaseMapper;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testplan.dto.CreateTestPlanRequest;
import com.uat.module.testplan.dto.UpdateExecutionRequest;
import com.uat.module.testplan.entity.TestExecution;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TestPlanServiceTest {

    @Mock
    private TestPlanMapper testPlanMapper;
    @Mock
    private TestExecutionMapper testExecutionMapper;
    @Mock
    private TestCaseMapper testCaseMapper;

    @InjectMocks
    private TestPlanService testPlanService;

    @Test
    void create_should_reject_test_case_from_other_project() {
        TestCase testCase = new TestCase();
        testCase.setId(5L);
        testCase.setProjectId(2L);
        when(testCaseMapper.selectById(5L)).thenReturn(testCase);

        CreateTestPlanRequest request = new CreateTestPlanRequest();
        request.setName("plan");
        request.setTestCaseIds(List.of(5L));

        assertThrows(BizException.class, () -> testPlanService.create(1L, request, 9L));
        verify(testExecutionMapper, never()).insert(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateExecution_should_reject_unknown_result() {
        TestExecution execution = new TestExecution();
        execution.setId(10L);
        when(testExecutionMapper.selectById(10L)).thenReturn(execution);

        UpdateExecutionRequest request = new UpdateExecutionRequest();
        request.setResult("BROKEN");

        assertThrows(BizException.class, () -> testPlanService.updateExecution(10L, request, 9L));
        verify(testExecutionMapper, never()).updateById(org.mockito.ArgumentMatchers.any());
    }
}
