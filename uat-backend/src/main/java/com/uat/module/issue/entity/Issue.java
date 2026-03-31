package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("issue")
@EqualsAndHashCode(callSuper = true)
public class Issue extends BaseEntity {

    @TableId(type = IdType.AUTO)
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
    private Long reporterId;
    private String jiraIssueKey;
    @TableLogic
    private Integer deleted;
}
