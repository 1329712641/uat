package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateIssueStatusRequest {

    @NotBlank
    private String status;
    private String remark;
    private String fixDescription;
    private String reproduceSteps;
    private String envInfo;
}
