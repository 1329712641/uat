package com.uat.module.issue.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class IssueVO {

    private Long id;
    private Long projectId;
    private String issueType;
    private String source;
    private String title;
    private String description;
    private String priority;
    private String status;
    private String moduleName;
    private String reqDocRef;
    private Long testCaseId;
    private String reproduceSteps;
    private String envInfo;
    private String fixDescription;
    private String rejectReason;
    private String reqChangeDoc;
    private Long assigneeId;
    private String assigneeName;
    private Long reporterId;
    private String reporterName;
    private String jiraIssueKey;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<IssueStatusHistoryVO> statusHistory;
    private List<IssueCommentVO> comments;

    @Data
    public static class IssueStatusHistoryVO {
        private String fromStatus;
        private String toStatus;
        private String remark;
        private String operatorName;
        private LocalDateTime createdAt;
    }

    @Data
    public static class IssueCommentVO {
        private Long id;
        private String content;
        private String authorName;
        private LocalDateTime createdAt;
    }
}
