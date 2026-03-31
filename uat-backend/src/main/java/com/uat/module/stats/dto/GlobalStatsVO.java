package com.uat.module.stats.dto;

import java.util.List;
import lombok.Data;

@Data
public class GlobalStatsVO {

    private long totalProjects;
    private long activeProjects;
    private List<ProjectSummaryVO> projectSummaries;

    @Data
    public static class ProjectSummaryVO {
        private Long projectId;
        private String projectName;
        private String clientName;
        private String status;
        private double passRate;
        private long totalIssues;
        private long openIssues;
        private double issueDensity;
        private double avgFixDuration;
        private double avgVerifyDuration;
    }
}
