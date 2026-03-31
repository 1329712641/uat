package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReviewIssueRequest {

    @NotBlank
    private String decision;
    private String rejectReason;
    private String reqChangeDoc;
}
