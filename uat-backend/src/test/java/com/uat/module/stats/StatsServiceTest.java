package com.uat.module.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.issue.IssueMapper;
import com.uat.module.project.ProjectMapper;
import com.uat.module.stats.dto.ProjectStatsVO;
import com.uat.module.testcase.TestCaseMapper;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testplan.TestExecutionMapper;
import com.uat.module.testplan.TestPlanMapper;
import com.uat.module.testplan.entity.TestExecution;
import com.uat.module.testplan.entity.TestPlan;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private TestCaseMapper testCaseMapper;
    @Mock
    private TestExecutionMapper testExecutionMapper;
    @Mock
    private TestPlanMapper testPlanMapper;
    @Mock
    private IssueMapper issueMapper;

    @InjectMocks
    private StatsService statsService;

    @Test
    void getProjectStats_should_only_count_executions_under_project_plans() {
        TestPlan plan = new TestPlan();
        plan.setId(10L);
        plan.setProjectId(1L);

        TestCase testCase = new TestCase();
        testCase.setId(1L);
        testCase.setProjectId(1L);

        TestExecution execution1 = new TestExecution();
        execution1.setTestPlanId(10L);
        execution1.setResult("PASS");

        TestExecution execution2 = new TestExecution();
        execution2.setTestPlanId(10L);
        execution2.setResult("FAIL");

        when(testCaseMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(testCase));
        when(testPlanMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(plan));
        when(testExecutionMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(execution1, execution2));
        when(issueMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        ProjectStatsVO stats = statsService.getProjectStats(1L);

        assertEquals(1, stats.getTotalCases());
        assertEquals(2, stats.getTotalExecutions());
        assertEquals(1, stats.getPassCount());
        assertEquals(1, stats.getFailCount());
        assertEquals(50.0, stats.getPassRate());
    }
}
