package com.uat.module.testcase.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateTestCaseRequest {

    private String moduleName;
    @NotBlank
    private String title;
    private String precondition;
    @NotBlank
    private String steps;
    @NotBlank
    private String expectedResult;
    private String priority = "MEDIUM";
    private String reqDocRef;
}
