package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignIssueRequest {

    @NotNull
    private Long assigneeId;
    private String remark;
}
