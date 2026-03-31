package com.uat.module.testcase.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TestCaseVO {

    private Long id;
    private Long projectId;
    private String moduleName;
    private String title;
    private String precondition;
    private String steps;
    private String expectedResult;
    private String priority;
    private String status;
    private String reqDocRef;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
