package com.uat.module.stats.dto;

import java.util.List;
import lombok.Data;

@Data
public class ProjectStatsVO {

    private long totalCases;
    private long totalExecutions;
    private long passCount;
    private long failCount;
    private double passRate;
    private long totalIssues;
    private List<NameCountVO> priorityDistribution;
    private List<NameCountVO> statusDistribution;
    private List<NameCountVO> moduleDistribution;
    private List<TrendVO> issueTrend;

    @Data
    public static class NameCountVO {
        private String name;
        private Long count;
    }

    @Data
    public static class TrendVO {
        private String date;
        private Long created;
        private Long closed;
    }
}
