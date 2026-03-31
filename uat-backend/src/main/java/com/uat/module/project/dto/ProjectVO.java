package com.uat.module.project.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ProjectVO {

    private Long id;
    private String name;
    private String version;
    private String clientName;
    private String description;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
