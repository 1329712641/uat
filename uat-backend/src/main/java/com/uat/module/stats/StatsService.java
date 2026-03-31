package com.uat.module.stats;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.issue.IssueMapper;
import com.uat.module.issue.entity.Issue;
import com.uat.module.project.ProjectMapper;
import com.uat.module.project.entity.Project;
import com.uat.module.stats.dto.GlobalStatsVO;
import com.uat.module.stats.dto.ProjectStatsVO;
import com.uat.module.testcase.TestCaseMapper;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testplan.TestExecutionMapper;
import com.uat.module.testplan.TestPlanMapper;
import com.uat.module.testplan.entity.TestExecution;
import com.uat.module.testplan.entity.TestPlan;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final ProjectMapper projectMapper;
    private final TestCaseMapper testCaseMapper;
    private final TestExecutionMapper testExecutionMapper;
    private final TestPlanMapper testPlanMapper;
    private final IssueMapper issueMapper;

    public ProjectStatsVO getProjectStats(Long projectId) {
        List<TestCase> testCases = testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>().eq(TestCase::getProjectId, projectId));
        List<Long> planIds = testPlanMapper.selectList(new LambdaQueryWrapper<TestPlan>().eq(TestPlan::getProjectId, projectId))
                .stream()
                .map(TestPlan::getId)
                .toList();
        List<TestExecution> executions = planIds.isEmpty()
                ? List.of()
                : testExecutionMapper.selectList(new LambdaQueryWrapper<TestExecution>().in(TestExecution::getTestPlanId, planIds));
        List<Issue> issues = issueMapper.selectList(new LambdaQueryWrapper<Issue>().eq(Issue::getProjectId, projectId));

        ProjectStatsVO vo = new ProjectStatsVO();
        vo.setTotalCases(testCases.size());
        vo.setTotalExecutions(executions.size());
        vo.setPassCount(executions.stream().filter(item -> "PASS".equals(item.getResult())).count());
        vo.setFailCount(executions.stream().filter(item -> "FAIL".equals(item.getResult())).count());
        vo.setPassRate(vo.getTotalExecutions() == 0 ? 0 : vo.getPassCount() * 100.0 / vo.getTotalExecutions());
        vo.setTotalIssues(issues.size());
        vo.setPriorityDistribution(groupCount(issues.stream().map(Issue::getPriority).toList()));
        vo.setStatusDistribution(groupCount(issues.stream().map(Issue::getStatus).toList()));
        vo.setModuleDistribution(groupCount(issues.stream().map(Issue::getModuleName).toList()));
        vo.setIssueTrend(mockTrend());
        return vo;
    }

    public GlobalStatsVO getGlobalStats() {
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<Project>().orderByDesc(Project::getId));
        GlobalStatsVO vo = new GlobalStatsVO();
        vo.setTotalProjects(projects.size());
        vo.setActiveProjects(projects.stream().filter(project -> "ACTIVE".equals(project.getStatus())).count());
        vo.setProjectSummaries(projects.stream().map(project -> {
            ProjectStatsVO stats = getProjectStats(project.getId());
            GlobalStatsVO.ProjectSummaryVO item = new GlobalStatsVO.ProjectSummaryVO();
            item.setProjectId(project.getId());
            item.setProjectName(project.getName());
            item.setClientName(project.getClientName());
            item.setStatus(project.getStatus());
            item.setPassRate(stats.getPassRate());
            item.setTotalIssues(stats.getTotalIssues());
            item.setOpenIssues(stats.getStatusDistribution().stream()
                    .filter(dist -> !Set.of("CLOSED", "REJECTED").contains(dist.getName()))
                    .mapToLong(ProjectStatsVO.NameCountVO::getCount).sum());
            item.setIssueDensity(stats.getTotalCases() == 0 ? 0 : (double) stats.getTotalIssues() / stats.getTotalCases());
            item.setAvgFixDuration(0);
            item.setAvgVerifyDuration(0);
            return item;
        }).toList());
        return vo;
    }

    private List<ProjectStatsVO.NameCountVO> groupCount(List<String> names) {
        return names.stream().filter(name -> name != null && !name.isBlank()).distinct().map(name -> {
            ProjectStatsVO.NameCountVO item = new ProjectStatsVO.NameCountVO();
            item.setName(name);
            item.setCount(names.stream().filter(name::equals).count());
            return item;
        }).toList();
    }

    private List<ProjectStatsVO.TrendVO> mockTrend() {
        List<ProjectStatsVO.TrendVO> items = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            ProjectStatsVO.TrendVO item = new ProjectStatsVO.TrendVO();
            item.setDate(LocalDate.now().minusDays(i).toString());
            item.setCreated(0L);
            item.setClosed(0L);
            items.add(item);
        }
        return items;
    }
}
