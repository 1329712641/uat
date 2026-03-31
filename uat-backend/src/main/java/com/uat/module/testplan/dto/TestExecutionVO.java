package com.uat.module.testplan.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TestExecutionVO {

    private Long id;
    private Long testPlanId;
    private Long testCaseId;
    private String moduleName;
    private String testCaseTitle;
    private String steps;
    private String expectedResult;
    private String priority;
    private String result;
    private String remark;
    private String attachmentPath;
    private Long issueId;
    private Long executedBy;
    private LocalDateTime executedAt;
}
