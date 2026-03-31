package com.uat.module.testcase.dto;

import lombok.Data;

@Data
public class UpdateTestCaseRequest {

    private String moduleName;
    private String title;
    private String precondition;
    private String steps;
    private String expectedResult;
    private String priority;
    private String status;
    private String reqDocRef;
}
