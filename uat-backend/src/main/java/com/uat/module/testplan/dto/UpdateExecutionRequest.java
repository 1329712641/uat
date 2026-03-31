package com.uat.module.testplan.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateExecutionRequest {

    @NotBlank
    private String result;
    private String remark;
    private String attachmentPath;
}
