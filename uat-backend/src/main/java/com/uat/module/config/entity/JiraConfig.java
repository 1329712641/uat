package com.uat.module.config.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.uat.common.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("jira_config")
@EqualsAndHashCode(callSuper = true)
public class JiraConfig extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String jiraServerUrl;
    private String jiraProjectKey;
    private String apiToken;
    private String username;
    private Integer enabled;
    private Integer syncInterval;
    private LocalDateTime lastSyncAt;
}
