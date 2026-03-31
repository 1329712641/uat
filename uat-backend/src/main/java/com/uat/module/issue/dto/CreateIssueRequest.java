package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateIssueRequest {

    @NotBlank
    private String title;
    private String description;
    private String moduleName;
    private String priority = "MEDIUM";
    private String envInfo;
    private Long testCaseId;
}
