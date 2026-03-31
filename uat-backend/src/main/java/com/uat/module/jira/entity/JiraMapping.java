package com.uat.module.jira.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("jira_mapping")
public class JiraMapping {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long issueId;
    private String jiraIssueKey;
    private String jiraIssueId;
    private LocalDateTime lastSyncedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
