package com.uat.module.testplan.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TestPlanVO {

    private Long id;
    private Long projectId;
    private String name;
    private String description;
    private Long assigneeId;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long totalCount;
    private long executedCount;
    private long passCount;
    private long failCount;
}
