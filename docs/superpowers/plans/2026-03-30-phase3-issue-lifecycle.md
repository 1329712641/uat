# UAT平台 Phase 3：问题闭环 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现客户问题反馈入口、缺陷双链路流转（缺陷链路 + 需求变更链路）、邮件通知，打通从客户提交问题到开发修复再到客户确认的完整闭环。

**Architecture:** 新增 `issue` 模块统一管理缺陷与需求变更（通过 `issue_type` 区分），新增 `notification` 模块处理邮件通知。Issue 状态机根据 `issue_type` 走不同流转路径。Phase 2 执行失败时创建 Issue 的 `issueId` 在本阶段填充。

**Tech Stack:** Spring Boot 3 + JavaMailSender + MyBatis-Plus（后端）/ Vue 3 + Element Plus（前端）

**依赖:** Phase 1（认证、用户、项目）和 Phase 2（测试执行、用例）已完成

---

## 文件结构

### 后端新增

```
src/main/java/com/uat/module/
├── issue/
│   ├── IssueController.java
│   ├── IssueService.java
│   ├── IssueMapper.java
│   ├── IssueCommentMapper.java
│   ├── IssueAttachmentMapper.java
│   ├── IssueStatusHistoryMapper.java
│   ├── entity/
│   │   ├── Issue.java
│   │   ├── IssueComment.java
│   │   ├── IssueAttachment.java
│   │   └── IssueStatusHistory.java
│   └── dto/
│       ├── CreateIssueRequest.java
│       ├── ReviewIssueRequest.java
│       ├── AssignIssueRequest.java
│       ├── UpdateIssueStatusRequest.java
│       ├── AddCommentRequest.java
│       └── IssueVO.java
└── notification/
    ├── NotificationService.java
    └── NotificationEvent.java

src/main/resources/sql/
└── phase3.sql
```

### 前端新增

```
src/
├── api/
│   └── issue.js
└── views/
    ├── feedback/
    │   ├── FeedbackListView.vue       # 客户问题反馈入口（CLIENT 视图）
    │   └── FeedbackSubmitView.vue     # 提交问题表单
    └── issue/
        ├── IssueListView.vue          # 缺陷列表（内部团队视图）
        ├── IssueDetailView.vue        # 缺陷详情（流转操作 + 评论时间线）
        └── components/
            ├── StatusTimeline.vue     # 状态变更时间线
            └── ReviewDialog.vue      # 产品经理评审对话框
```

---

## Task 1：数据库表设计

**Files:**
- Create: `src/main/resources/sql/phase3.sql`

- [ ] **Step 1: 创建 Issue 主表**

```sql
-- src/main/resources/sql/phase3.sql
USE uat_platform;

CREATE TABLE `issue` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`       BIGINT       NOT NULL,
  `issue_type`       VARCHAR(30)  NOT NULL COMMENT 'BUG | REQUIREMENT_CHANGE',
  `source`           VARCHAR(30)  NOT NULL COMMENT 'CLIENT_FEEDBACK | TEST_EXECUTION',
  `title`            VARCHAR(200) NOT NULL,
  `description`      TEXT,
  `priority`         VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM' COMMENT 'CRITICAL/HIGH/MEDIUM/LOW',
  `status`           VARCHAR(30)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT '见状态机',
  `module_name`      VARCHAR(100) COMMENT '关联功能模块',
  `req_doc_ref`      VARCHAR(200) COMMENT '关联需求文档章节',
  `test_case_id`     BIGINT       COMMENT '来自测试执行时关联的用例',
  `reproduce_steps`  TEXT         COMMENT '复现步骤（测试人员填写）',
  `env_info`         VARCHAR(500) COMMENT '环境信息（浏览器/操作系统等）',
  `fix_description`  TEXT         COMMENT '修复说明（开发人员填写）',
  `reject_reason`    TEXT         COMMENT '驳回原因（产品经理填写）',
  `req_change_doc`   VARCHAR(500) COMMENT '需求变更文档MinIO路径',
  `assignee_id`      BIGINT       COMMENT '当前指派人',
  `reporter_id`      BIGINT       NOT NULL COMMENT '提交人',
  `jira_issue_key`   VARCHAR(100) COMMENT 'Jira Issue编号（Phase 4填充）',
  `deleted`          TINYINT      NOT NULL DEFAULT 0,
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_reporter_id` (`reporter_id`),
  KEY `idx_assignee_id` (`assignee_id`),
  KEY `idx_status` (`project_id`, `status`)
) ENGINE=InnoDB COMMENT='缺陷与问题反馈';
```

- [ ] **Step 2: 创建评论表**

```sql
CREATE TABLE `issue_comment` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT,
  `issue_id`    BIGINT   NOT NULL,
  `content`     TEXT     NOT NULL,
  `author_id`   BIGINT   NOT NULL,
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`issue_id`)
) ENGINE=InnoDB COMMENT='问题评论';
```

- [ ] **Step 3: 创建附件表**

```sql
CREATE TABLE `issue_attachment` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `issue_id`     BIGINT       NOT NULL,
  `file_name`    VARCHAR(200) NOT NULL,
  `file_path`    VARCHAR(500) NOT NULL COMMENT 'MinIO路径',
  `uploaded_by`  BIGINT       NOT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`issue_id`)
) ENGINE=InnoDB COMMENT='问题附件';
```

- [ ] **Step 4: 创建状态变更历史表**

```sql
CREATE TABLE `issue_status_history` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `issue_id`    BIGINT      NOT NULL,
  `from_status` VARCHAR(30),
  `to_status`   VARCHAR(30) NOT NULL,
  `remark`      VARCHAR(500) COMMENT '操作备注',
  `operator_id` BIGINT      NOT NULL,
  `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`issue_id`)
) ENGINE=InnoDB COMMENT='问题状态变更历史';
```

- [ ] **Step 5: 创建通知记录表**

```sql
CREATE TABLE `notification` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `issue_id`     BIGINT       NOT NULL,
  `recipient_id` BIGINT       NOT NULL,
  `email`        VARCHAR(100) NOT NULL,
  `subject`      VARCHAR(200) NOT NULL,
  `content`      TEXT         NOT NULL,
  `sent`         TINYINT      NOT NULL DEFAULT 0,
  `sent_at`      DATETIME,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`issue_id`)
) ENGINE=InnoDB COMMENT='邮件通知记录';
```

- [ ] **Step 6: 提交**

```bash
git add src/main/resources/sql/phase3.sql
git commit -m "feat: add phase3 database schema for issues, comments, attachments, notifications"
```

---

## Task 2：Issue 实体与 Mapper

**Files:**
- Create: `src/main/java/com/uat/module/issue/entity/Issue.java`
- Create: `src/main/java/com/uat/module/issue/entity/IssueComment.java`
- Create: `src/main/java/com/uat/module/issue/entity/IssueAttachment.java`
- Create: `src/main/java/com/uat/module/issue/entity/IssueStatusHistory.java`
- Create: `src/main/java/com/uat/module/issue/IssueMapper.java`
- Create: `src/main/java/com/uat/module/issue/IssueCommentMapper.java`
- Create: `src/main/java/com/uat/module/issue/IssueAttachmentMapper.java`
- Create: `src/main/java/com/uat/module/issue/IssueStatusHistoryMapper.java`

- [ ] **Step 1: 创建 Issue 实体**

```java
// src/main/java/com/uat/module/issue/entity/Issue.java
package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("issue")
public class Issue {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String issueType;       // BUG | REQUIREMENT_CHANGE
    private String source;          // CLIENT_FEEDBACK | TEST_EXECUTION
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
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 创建其他实体**

```java
// src/main/java/com/uat/module/issue/entity/IssueComment.java
package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("issue_comment")
public class IssueComment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long issueId;
    private String content;
    private Long authorId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

```java
// src/main/java/com/uat/module/issue/entity/IssueAttachment.java
package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("issue_attachment")
public class IssueAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long issueId;
    private String fileName;
    private String filePath;
    private Long uploadedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

```java
// src/main/java/com/uat/module/issue/entity/IssueStatusHistory.java
package com.uat.module.issue.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("issue_status_history")
public class IssueStatusHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long issueId;
    private String fromStatus;
    private String toStatus;
    private String remark;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: 创建 Mapper**

```java
// src/main/java/com/uat/module/issue/IssueMapper.java
package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.Issue;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueMapper extends BaseMapper<Issue> {}
```

```java
// src/main/java/com/uat/module/issue/IssueCommentMapper.java
package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.IssueComment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueCommentMapper extends BaseMapper<IssueComment> {}
```

```java
// src/main/java/com/uat/module/issue/IssueAttachmentMapper.java
package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.IssueAttachment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueAttachmentMapper extends BaseMapper<IssueAttachment> {}
```

```java
// src/main/java/com/uat/module/issue/IssueStatusHistoryMapper.java
package com.uat.module.issue;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.issue.entity.IssueStatusHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IssueStatusHistoryMapper extends BaseMapper<IssueStatusHistory> {}
```

- [ ] **Step 4: 提交**

```bash
git add src/main/java/com/uat/module/issue/
git commit -m "feat: add Issue entities and mappers"
```

---

## Task 3：Issue DTO

**Files:**
- Create: `src/main/java/com/uat/module/issue/dto/CreateIssueRequest.java`
- Create: `src/main/java/com/uat/module/issue/dto/ReviewIssueRequest.java`
- Create: `src/main/java/com/uat/module/issue/dto/AssignIssueRequest.java`
- Create: `src/main/java/com/uat/module/issue/dto/UpdateIssueStatusRequest.java`
- Create: `src/main/java/com/uat/module/issue/dto/AddCommentRequest.java`
- Create: `src/main/java/com/uat/module/issue/dto/IssueVO.java`

- [ ] **Step 1: 创建所有 DTO**

```java
// src/main/java/com/uat/module/issue/dto/CreateIssueRequest.java
package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateIssueRequest {
    @NotBlank private String title;
    private String description;
    private String moduleName;
    private String priority = "MEDIUM";
    private String envInfo;
    // 来自测试执行时由系统填充，客户提交时为 null
    private Long testCaseId;
}
```

```java
// src/main/java/com/uat/module/issue/dto/ReviewIssueRequest.java
package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReviewIssueRequest {
    // BUG | REQUIREMENT_CHANGE | REJECTED
    @NotBlank private String decision;
    private String rejectReason;     // decision=REJECTED 时必填
    private String reqChangeDoc;     // decision=REQUIREMENT_CHANGE 纳入开发时可附文档路径
}
```

```java
// src/main/java/com/uat/module/issue/dto/AssignIssueRequest.java
package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignIssueRequest {
    @NotNull private Long assigneeId;
    private String remark;
}
```

```java
// src/main/java/com/uat/module/issue/dto/UpdateIssueStatusRequest.java
package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateIssueStatusRequest {
    @NotBlank private String status;
    private String remark;
    private String fixDescription;   // 开发人员提交修复时填写
    private String reproduceSteps;   // 测试人员填写复现步骤时填写
    private String envInfo;
}
```

```java
// src/main/java/com/uat/module/issue/dto/AddCommentRequest.java
package com.uat.module.issue.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddCommentRequest {
    @NotBlank private String content;
}
```

```java
// src/main/java/com/uat/module/issue/dto/IssueVO.java
package com.uat.module.issue.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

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
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/issue/dto/
git commit -m "feat: add Issue DTOs"
```

---

## Task 4：邮件通知 Service

**Files:**
- Create: `src/main/java/com/uat/module/notification/NotificationService.java`
- Modify: `src/main/resources/application.yml`

- [ ] **Step 1: 在 application.yml 中添加邮件配置**

在 `application.yml` 的 `spring:` 节点下添加：

```yaml
  mail:
    host: smtp.example.com
    port: 465
    username: no-reply@example.com
    password: your_email_password
    properties:
      mail:
        smtp:
          ssl:
            enable: true
          auth: true
```

并在 `pom.xml` 中添加依赖：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

- [ ] **Step 2: 创建 NotificationService**

```java
// src/main/java/com/uat/module/notification/NotificationService.java
package com.uat.module.notification;

import com.uat.module.issue.entity.Issue;
import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import com.uat.module.project.ProjectMemberMapper;
import com.uat.module.project.entity.ProjectMember;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final JavaMailSender mailSender;
    private final UserMapper userMapper;
    private final ProjectMemberMapper memberMapper;

    // 客户提交问题后，通知项目内所有产品经理和测试人员
    @Async
    public void notifyIssueCreated(Issue issue) {
        List<String> roles = List.of("PRODUCT_MANAGER", "TESTER");
        List<ProjectMember> members = memberMapper.selectList(
            new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, issue.getProjectId())
                .in(ProjectMember::getProjectRole, roles)
        );
        for (ProjectMember member : members) {
            User user = userMapper.selectById(member.getUserId());
            if (user != null && user.getEmail() != null) {
                sendEmail(
                    user.getEmail(),
                    "[UAT平台] 新问题反馈：" + issue.getTitle(),
                    String.format("你好 %s，\n\n收到新的问题反馈，请及时评审。\n\n问题标题：%s\n问题描述：%s\n\n请登录 UAT 平台处理。",
                        user.getRealName(), issue.getTitle(), issue.getDescription())
                );
            }
        }
    }

    // 产品经理分配给开发后，通知被分配人
    @Async
    public void notifyIssueAssigned(Issue issue, Long assigneeId) {
        User assignee = userMapper.selectById(assigneeId);
        if (assignee != null && assignee.getEmail() != null) {
            sendEmail(
                assignee.getEmail(),
                "[UAT平台] 问题已分配给你：" + issue.getTitle(),
                String.format("你好 %s，\n\n以下问题已分配给你处理。\n\n问题标题：%s\n问题类型：%s\n优先级：%s\n\n请登录 UAT 平台处理。",
                    assignee.getRealName(), issue.getTitle(),
                    "BUG".equals(issue.getIssueType()) ? "缺陷" : "需求变更",
                    issue.getPriority())
            );
        }
    }

    // 开发修复完成后，通知测试人员验证
    @Async
    public void notifyReadyForVerification(Issue issue) {
        List<ProjectMember> testers = memberMapper.selectList(
            new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, issue.getProjectId())
                .eq(ProjectMember::getProjectRole, "TESTER")
        );
        for (ProjectMember member : testers) {
            User user = userMapper.selectById(member.getUserId());
            if (user != null && user.getEmail() != null) {
                sendEmail(
                    user.getEmail(),
                    "[UAT平台] 问题待验证：" + issue.getTitle(),
                    String.format("你好 %s，\n\n以下问题已完成修复，请验证。\n\n问题标题：%s\n修复说明：%s\n\n请登录 UAT 平台验证。",
                        user.getRealName(), issue.getTitle(), issue.getFixDescription())
                );
            }
        }
    }

    // 测试验证通过后，通知客户确认
    @Async
    public void notifyClientForConfirmation(Issue issue) {
        User reporter = userMapper.selectById(issue.getReporterId());
        if (reporter != null && reporter.getEmail() != null) {
            sendEmail(
                reporter.getEmail(),
                "[UAT平台] 你的问题已修复，请确认：" + issue.getTitle(),
                String.format("你好 %s，\n\n你提交的问题已完成修复并经测试验证，请登录 UAT 平台确认是否满意。\n\n问题标题：%s\n修复说明：%s",
                    reporter.getRealName(), issue.getTitle(), issue.getFixDescription())
            );
        }
    }

    // 问题驳回后，通知提交人
    @Async
    public void notifyIssueRejected(Issue issue) {
        User reporter = userMapper.selectById(issue.getReporterId());
        if (reporter != null && reporter.getEmail() != null) {
            sendEmail(
                reporter.getEmail(),
                "[UAT平台] 你的问题反馈已处理：" + issue.getTitle(),
                String.format("你好 %s，\n\n你提交的问题经评审后不纳入本期处理。\n\n问题标题：%s\n处理说明：%s",
                    reporter.getRealName(), issue.getTitle(), issue.getRejectReason())
            );
        }
    }

    private void sendEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("邮件发送成功: to={}, subject={}", to, subject);
        } catch (Exception e) {
            log.error("邮件发送失败: to={}, error={}", to, e.getMessage());
        }
    }
}
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/module/notification/ src/main/resources/application.yml pom.xml
git commit -m "feat: add email notification service with async sending"
```

---

## Task 5：Issue Service（状态机核心）

**Files:**
- Create: `src/main/java/com/uat/module/issue/IssueService.java`
- Test: `src/test/java/com/uat/issue/IssueServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/issue/IssueServiceTest.java
package com.uat.issue;

import com.uat.common.exception.BizException;
import com.uat.module.issue.IssueService;
import com.uat.module.issue.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class IssueServiceTest {

    @Autowired IssueService issueService;

    private IssueVO createClientFeedback(String title) {
        CreateIssueRequest req = new CreateIssueRequest();
        req.setTitle(title);
        req.setDescription("描述：" + title);
        req.setModuleName("登录模块");
        return issueService.createFromClientFeedback(1L, req, 1L);
    }

    @Test
    void clientFeedback_initialStatus_isPendingReview() {
        var issue = createClientFeedback("登录按钮无响应");
        assertThat(issue.getStatus()).isEqualTo("PENDING_REVIEW");
        assertThat(issue.getSource()).isEqualTo("CLIENT_FEEDBACK");
        assertThat(issue.getIssueType()).isNull();
    }

    @Test
    void review_asBug_statusBecomesWaitingReproduce() {
        var issue = createClientFeedback("页面崩溃");
        ReviewIssueRequest req = new ReviewIssueRequest();
        req.setDecision("BUG");
        var updated = issueService.review(issue.getId(), req, 1L);
        assertThat(updated.getIssueType()).isEqualTo("BUG");
        assertThat(updated.getStatus()).isEqualTo("WAITING_REPRODUCE");
    }

    @Test
    void review_asRejected_statusBecomesRejected() {
        var issue = createClientFeedback("无效问题");
        ReviewIssueRequest req = new ReviewIssueRequest();
        req.setDecision("REJECTED");
        req.setRejectReason("此为正常业务行为，不作修改");
        var updated = issueService.review(issue.getId(), req, 1L);
        assertThat(updated.getStatus()).isEqualTo("REJECTED");
        assertThat(updated.getRejectReason()).isEqualTo("此为正常业务行为，不作修改");
    }

    @Test
    void review_asRequirementChange_dev_decided_statusBecomesInDev() {
        var issue = createClientFeedback("新增导出功能");
        ReviewIssueRequest reviewReq = new ReviewIssueRequest();
        reviewReq.setDecision("REQUIREMENT_CHANGE");
        var reviewed = issueService.review(issue.getId(), reviewReq, 1L);
        assertThat(reviewed.getStatus()).isEqualTo("PENDING_DECISION");

        AssignIssueRequest assignReq = new AssignIssueRequest();
        assignReq.setAssigneeId(2L);
        var assigned = issueService.assign(reviewed.getId(), assignReq, 1L);
        assertThat(assigned.getStatus()).isEqualTo("IN_DEV");
        assertThat(assigned.getAssigneeId()).isEqualTo(2L);
    }

    @Test
    void bugFlow_fullLifecycle() {
        var issue = createClientFeedback("支付失败");

        // 评审为缺陷
        ReviewIssueRequest rr = new ReviewIssueRequest();
        rr.setDecision("BUG");
        issueService.review(issue.getId(), rr, 1L);

        // 测试复现
        UpdateIssueStatusRequest reproduceReq = new UpdateIssueStatusRequest();
        reproduceReq.setStatus("WAITING_ASSIGN");
        reproduceReq.setReproduceSteps("1.点支付\n2.报错");
        reproduceReq.setEnvInfo("Chrome 120 / Windows 11");
        issueService.updateStatus(issue.getId(), reproduceReq, 1L);

        // 分配开发
        AssignIssueRequest ar = new AssignIssueRequest();
        ar.setAssigneeId(2L);
        issueService.assign(issue.getId(), ar, 1L);

        // 开发修复
        UpdateIssueStatusRequest fixReq = new UpdateIssueStatusRequest();
        fixReq.setStatus("WAITING_VERIFY");
        fixReq.setFixDescription("修复了支付接口参数校验逻辑");
        issueService.updateStatus(issue.getId(), fixReq, 2L);

        // 测试验证通过
        UpdateIssueStatusRequest verifyReq = new UpdateIssueStatusRequest();
        verifyReq.setStatus("WAITING_CLIENT_CONFIRM");
        issueService.updateStatus(issue.getId(), verifyReq, 1L);

        // 客户确认
        UpdateIssueStatusRequest confirmReq = new UpdateIssueStatusRequest();
        confirmReq.setStatus("CLOSED");
        var closed = issueService.updateStatus(issue.getId(), confirmReq, 1L);

        assertThat(closed.getStatus()).isEqualTo("CLOSED");
        assertThat(closed.getStatusHistory()).hasSizeGreaterThanOrEqualTo(5);
    }

    @Test
    void statusHistory_recordsEveryTransition() {
        var issue = createClientFeedback("历史记录测试");
        ReviewIssueRequest rr = new ReviewIssueRequest();
        rr.setDecision("BUG");
        issueService.review(issue.getId(), rr, 1L);

        var detail = issueService.getById(issue.getId(), 1L);
        assertThat(detail.getStatusHistory()).hasSize(1);
        assertThat(detail.getStatusHistory().get(0).getFromStatus()).isEqualTo("PENDING_REVIEW");
        assertThat(detail.getStatusHistory().get(0).getToStatus()).isEqualTo("WAITING_REPRODUCE");
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=IssueServiceTest
```
预期：FAIL，`IssueService` 不存在

- [ ] **Step 3: 实现 IssueService**

```java
// src/main/java/com/uat/module/issue/IssueService.java
package com.uat.module.issue;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.module.issue.dto.*;
import com.uat.module.issue.entity.*;
import com.uat.module.notification.NotificationService;
import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IssueService {

    private final IssueMapper issueMapper;
    private final IssueCommentMapper commentMapper;
    private final IssueAttachmentMapper attachmentMapper;
    private final IssueStatusHistoryMapper historyMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    // ── 客户提交问题反馈 ──────────────────────────────────────────
    @Transactional
    public IssueVO createFromClientFeedback(Long projectId, CreateIssueRequest req, Long reporterId) {
        Issue issue = new Issue();
        issue.setProjectId(projectId);
        issue.setSource("CLIENT_FEEDBACK");
        issue.setTitle(req.getTitle());
        issue.setDescription(req.getDescription());
        issue.setModuleName(req.getModuleName());
        issue.setPriority(req.getPriority() != null ? req.getPriority() : "MEDIUM");
        issue.setEnvInfo(req.getEnvInfo());
        issue.setStatus("PENDING_REVIEW");
        issue.setReporterId(reporterId);
        issueMapper.insert(issue);
        notificationService.notifyIssueCreated(issue);
        return getById(issue.getId(), reporterId);
    }

    // ── 测试执行失败时创建缺陷 ─────────────────────────────────────
    @Transactional
    public IssueVO createFromTestExecution(Long projectId, CreateIssueRequest req,
                                            Long testCaseId, Long reporterId) {
        Issue issue = new Issue();
        issue.setProjectId(projectId);
        issue.setSource("TEST_EXECUTION");
        issue.setIssueType("BUG");
        issue.setTitle(req.getTitle());
        issue.setDescription(req.getDescription());
        issue.setModuleName(req.getModuleName());
        issue.setPriority(req.getPriority() != null ? req.getPriority() : "MEDIUM");
        issue.setTestCaseId(testCaseId);
        issue.setStatus("WAITING_REPRODUCE");  // 来自测试执行，跳过评审
        issue.setReporterId(reporterId);
        issueMapper.insert(issue);
        recordHistory(issue.getId(), null, "WAITING_REPRODUCE", "来自测试执行自动创建", reporterId);
        return getById(issue.getId(), reporterId);
    }

    // ── 产品经理评审 ──────────────────────────────────────────────
    @Transactional
    public IssueVO review(Long issueId, ReviewIssueRequest req, Long operatorId) {
        Issue issue = requireIssue(issueId);
        if (!"PENDING_REVIEW".equals(issue.getStatus())) {
            throw new BizException("当前状态不允许评审");
        }
        String fromStatus = issue.getStatus();

        switch (req.getDecision()) {
            case "BUG" -> {
                issue.setIssueType("BUG");
                issue.setStatus("WAITING_REPRODUCE");
            }
            case "REQUIREMENT_CHANGE" -> {
                issue.setIssueType("REQUIREMENT_CHANGE");
                issue.setStatus("PENDING_DECISION");
                if (req.getReqChangeDoc() != null) issue.setReqChangeDoc(req.getReqChangeDoc());
            }
            case "REJECTED" -> {
                if (req.getRejectReason() == null || req.getRejectReason().isBlank()) {
                    throw new BizException("驳回时必须填写原因");
                }
                issue.setStatus("REJECTED");
                issue.setRejectReason(req.getRejectReason());
            }
            default -> throw new BizException("无效的评审决策：" + req.getDecision());
        }

        issueMapper.updateById(issue);
        recordHistory(issueId, fromStatus, issue.getStatus(), req.getDecision(), operatorId);

        if ("REJECTED".equals(issue.getStatus())) {
            notificationService.notifyIssueRejected(issue);
        }
        return getById(issueId, operatorId);
    }

    // ── 分配开发人员 ──────────────────────────────────────────────
    @Transactional
    public IssueVO assign(Long issueId, AssignIssueRequest req, Long operatorId) {
        Issue issue = requireIssue(issueId);
        List<String> assignableStatuses = List.of("WAITING_ASSIGN", "PENDING_DECISION");
        if (!assignableStatuses.contains(issue.getStatus())) {
            throw new BizException("当前状态不允许分配");
        }
        String fromStatus = issue.getStatus();
        issue.setAssigneeId(req.getAssigneeId());
        issue.setStatus("IN_DEV");
        issueMapper.updateById(issue);
        recordHistory(issueId, fromStatus, "IN_DEV",
            req.getRemark() != null ? req.getRemark() : "分配给开发人员", operatorId);
        notificationService.notifyIssueAssigned(issue, req.getAssigneeId());
        return getById(issueId, operatorId);
    }

    // ── 通用状态更新（复现、修复、验证、确认、关闭） ────────────────
    @Transactional
    public IssueVO updateStatus(Long issueId, UpdateIssueStatusRequest req, Long operatorId) {
        Issue issue = requireIssue(issueId);
        validateTransition(issue, req.getStatus());
        String fromStatus = issue.getStatus();
        issue.setStatus(req.getStatus());

        if (req.getReproduceSteps() != null) issue.setReproduceSteps(req.getReproduceSteps());
        if (req.getEnvInfo() != null) issue.setEnvInfo(req.getEnvInfo());
        if (req.getFixDescription() != null) issue.setFixDescription(req.getFixDescription());

        issueMapper.updateById(issue);
        recordHistory(issueId, fromStatus, req.getStatus(), req.getRemark(), operatorId);

        // 状态触发通知
        if ("WAITING_VERIFY".equals(req.getStatus())) {
            notificationService.notifyReadyForVerification(issue);
        } else if ("WAITING_CLIENT_CONFIRM".equals(req.getStatus())) {
            notificationService.notifyClientForConfirmation(issue);
        }
        return getById(issueId, operatorId);
    }

    // ── 添加评论 ──────────────────────────────────────────────────
    @Transactional
    public void addComment(Long issueId, AddCommentRequest req, Long authorId) {
        requireIssue(issueId);
        IssueComment comment = new IssueComment();
        comment.setIssueId(issueId);
        comment.setContent(req.getContent());
        comment.setAuthorId(authorId);
        commentMapper.insert(comment);
    }

    // ── 查询 ──────────────────────────────────────────────────────
    public PageResult<IssueVO> list(Long projectId, String status, String issueType,
                                     String source, Long reporterId, int page, int size) {
        LambdaQueryWrapper<Issue> wrapper = new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .eq(status != null, Issue::getStatus, status)
                .eq(issueType != null, Issue::getIssueType, issueType)
                .eq(source != null, Issue::getSource, source)
                .eq(reporterId != null, Issue::getReporterId, reporterId)
                .orderByDesc(Issue::getCreatedAt);
        Page<Issue> p = issueMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.convert(issue -> toVO(issue, false)));
    }

    public IssueVO getById(Long issueId, Long currentUserId) {
        Issue issue = requireIssue(issueId);
        IssueVO vo = toVO(issue, true);

        // 状态历史
        List<IssueStatusHistory> histories = historyMapper.selectList(
            new LambdaQueryWrapper<IssueStatusHistory>()
                .eq(IssueStatusHistory::getIssueId, issueId)
                .orderByAsc(IssueStatusHistory::getCreatedAt)
        );
        List<Long> operatorIds = histories.stream().map(IssueStatusHistory::getOperatorId).distinct().toList();
        Map<Long, String> nameMap = operatorIds.isEmpty() ? Map.of() :
            userMapper.selectBatchIds(operatorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getRealName));

        vo.setStatusHistory(histories.stream().map(h -> {
            IssueVO.IssueStatusHistoryVO hvo = new IssueVO.IssueStatusHistoryVO();
            hvo.setFromStatus(h.getFromStatus());
            hvo.setToStatus(h.getToStatus());
            hvo.setRemark(h.getRemark());
            hvo.setOperatorName(nameMap.getOrDefault(h.getOperatorId(), "未知"));
            hvo.setCreatedAt(h.getCreatedAt());
            return hvo;
        }).toList());

        // 评论
        List<IssueComment> comments = commentMapper.selectList(
            new LambdaQueryWrapper<IssueComment>()
                .eq(IssueComment::getIssueId, issueId)
                .orderByAsc(IssueComment::getCreatedAt)
        );
        List<Long> authorIds = comments.stream().map(IssueComment::getAuthorId).distinct().toList();
        Map<Long, String> authorMap = authorIds.isEmpty() ? Map.of() :
            userMapper.selectBatchIds(authorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getRealName));

        vo.setComments(comments.stream().map(c -> {
            IssueVO.IssueCommentVO cvo = new IssueVO.IssueCommentVO();
            cvo.setId(c.getId());
            cvo.setContent(c.getContent());
            cvo.setAuthorName(authorMap.getOrDefault(c.getAuthorId(), "未知"));
            cvo.setCreatedAt(c.getCreatedAt());
            return cvo;
        }).toList());

        return vo;
    }

    // ── 私有方法 ──────────────────────────────────────────────────
    private Issue requireIssue(Long id) {
        Issue issue = issueMapper.selectById(id);
        if (issue == null) throw new BizException("问题不存在");
        return issue;
    }

    private void recordHistory(Long issueId, String fromStatus, String toStatus,
                                String remark, Long operatorId) {
        IssueStatusHistory h = new IssueStatusHistory();
        h.setIssueId(issueId);
        h.setFromStatus(fromStatus);
        h.setToStatus(toStatus);
        h.setRemark(remark);
        h.setOperatorId(operatorId);
        historyMapper.insert(h);
    }

    // 合法状态流转校验
    private void validateTransition(Issue issue, String toStatus) {
        String from = issue.getStatus();
        boolean valid = switch (from) {
            case "WAITING_REPRODUCE" -> "WAITING_ASSIGN".equals(toStatus);
            case "IN_DEV"            -> "WAITING_VERIFY".equals(toStatus);
            case "WAITING_VERIFY"    -> List.of("WAITING_CLIENT_CONFIRM", "IN_DEV").contains(toStatus);
            case "WAITING_CLIENT_CONFIRM" -> List.of("CLOSED", "IN_DEV").contains(toStatus);
            default -> false;
        };
        if (!valid) throw new BizException("不允许从 " + from + " 流转到 " + toStatus);
    }

    private IssueVO toVO(Issue issue, boolean withDetail) {
        IssueVO vo = new IssueVO();
        vo.setId(issue.getId());
        vo.setProjectId(issue.getProjectId());
        vo.setIssueType(issue.getIssueType());
        vo.setSource(issue.getSource());
        vo.setTitle(issue.getTitle());
        vo.setDescription(issue.getDescription());
        vo.setPriority(issue.getPriority());
        vo.setStatus(issue.getStatus());
        vo.setModuleName(issue.getModuleName());
        vo.setReqDocRef(issue.getReqDocRef());
        vo.setTestCaseId(issue.getTestCaseId());
        vo.setReproduceSteps(issue.getReproduceSteps());
        vo.setEnvInfo(issue.getEnvInfo());
        vo.setFixDescription(issue.getFixDescription());
        vo.setRejectReason(issue.getRejectReason());
        vo.setReqChangeDoc(issue.getReqChangeDoc());
        vo.setAssigneeId(issue.getAssigneeId());
        vo.setReporterId(issue.getReporterId());
        vo.setJiraIssueKey(issue.getJiraIssueKey());
        vo.setCreatedAt(issue.getCreatedAt());
        vo.setUpdatedAt(issue.getUpdatedAt());

        if (withDetail) {
            if (issue.getAssigneeId() != null) {
                User assignee = userMapper.selectById(issue.getAssigneeId());
                if (assignee != null) vo.setAssigneeName(assignee.getRealName());
            }
            User reporter = userMapper.selectById(issue.getReporterId());
            if (reporter != null) vo.setReporterName(reporter.getRealName());
        }
        return vo;
    }
}
```

- [ ] **Step 4: 运行测试，确认通过**

```bash
mvn test -Dtest=IssueServiceTest
```
预期：5 个测试均 PASS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/module/issue/IssueService.java src/test/java/com/uat/issue/
git commit -m "feat: add IssueService with dual-track state machine and notifications"
```

---

## Task 6：Issue Controller

**Files:**
- Create: `src/main/java/com/uat/module/issue/IssueController.java`

- [ ] **Step 1: 创建 Controller**

```java
// src/main/java/com/uat/module/issue/IssueController.java
package com.uat.module.issue;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.issue.dto.*;
import com.uat.module.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/issues")
@RequiredArgsConstructor
public class IssueController {

    private final IssueService issueService;

    // 客户提交问题反馈
    @PostMapping("/feedback")
    public Result<IssueVO> submitFeedback(@PathVariable Long projectId,
                                          @Valid @RequestBody CreateIssueRequest req,
                                          @AuthenticationPrincipal User user) {
        return Result.ok(issueService.createFromClientFeedback(projectId, req, user.getId()));
    }

    // 测试执行失败时创建关联缺陷
    @PostMapping("/from-execution")
    public Result<IssueVO> createFromExecution(@PathVariable Long projectId,
                                                @Valid @RequestBody CreateIssueRequest req,
                                                @RequestParam Long testCaseId,
                                                @AuthenticationPrincipal User user) {
        return Result.ok(issueService.createFromTestExecution(projectId, req, testCaseId, user.getId()));
    }

    // 查询问题列表（支持筛选）
    @GetMapping
    public Result<PageResult<IssueVO>> list(
            @PathVariable Long projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String issueType,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Long reporterId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(issueService.list(projectId, status, issueType, source, reporterId, page, size));
    }

    // 查询问题详情
    @GetMapping("/{issueId}")
    public Result<IssueVO> getById(@PathVariable Long projectId,
                                    @PathVariable Long issueId,
                                    @AuthenticationPrincipal User user) {
        return Result.ok(issueService.getById(issueId, user.getId()));
    }

    // 产品经理评审
    @PostMapping("/{issueId}/review")
    public Result<IssueVO> review(@PathVariable Long projectId,
                                   @PathVariable Long issueId,
                                   @Valid @RequestBody ReviewIssueRequest req,
                                   @AuthenticationPrincipal User user) {
        return Result.ok(issueService.review(issueId, req, user.getId()));
    }

    // 分配开发人员
    @PostMapping("/{issueId}/assign")
    public Result<IssueVO> assign(@PathVariable Long projectId,
                                   @PathVariable Long issueId,
                                   @Valid @RequestBody AssignIssueRequest req,
                                   @AuthenticationPrincipal User user) {
        return Result.ok(issueService.assign(issueId, req, user.getId()));
    }

    // 更新状态（复现、修复、验证、确认、关闭）
    @PostMapping("/{issueId}/status")
    public Result<IssueVO> updateStatus(@PathVariable Long projectId,
                                         @PathVariable Long issueId,
                                         @Valid @RequestBody UpdateIssueStatusRequest req,
                                         @AuthenticationPrincipal User user) {
        return Result.ok(issueService.updateStatus(issueId, req, user.getId()));
    }

    // 添加评论
    @PostMapping("/{issueId}/comments")
    public Result<?> addComment(@PathVariable Long projectId,
                                 @PathVariable Long issueId,
                                 @Valid @RequestBody AddCommentRequest req,
                                 @AuthenticationPrincipal User user) {
        issueService.addComment(issueId, req, user.getId());
        return Result.ok();
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/issue/IssueController.java
git commit -m "feat: add IssueController with all lifecycle endpoints"
```

---

## Task 7：关联 Phase 2 执行失败创建 Issue

**Files:**
- Modify: `src/main/java/com/uat/module/testplan/TestPlanService.java`
- Modify: `src/main/java/com/uat/module/testplan/TestExecutionMapper.java`

- [ ] **Step 1: 在 TestPlanService 中注入 IssueService**

在 `TestPlanService.java` 的 `updateExecution` 方法中，在 `exec.setResult(req.getResult())` 后添加创建 Issue 的逻辑。先在类顶部通过构造注入 `IssueService`（Lombok `@RequiredArgsConstructor` 自动处理）：

```java
private final IssueService issueService;
```

然后修改 `updateExecution` 方法，在 `exec.setResult(req.getResult())` 后添加：

```java
// 执行失败时自动创建关联缺陷（若尚未创建）
if ("FAIL".equals(req.getResult()) && exec.getIssueId() == null) {
    // 获取用例信息
    com.uat.module.testcase.entity.TestCase tc = testCaseMapper.selectById(exec.getTestCaseId());
    com.uat.module.issue.dto.CreateIssueRequest issueReq = new com.uat.module.issue.dto.CreateIssueRequest();
    issueReq.setTitle("【执行失败】" + (tc != null ? tc.getTitle() : "用例ID:" + exec.getTestCaseId()));
    issueReq.setDescription(req.getRemark());
    issueReq.setModuleName(tc != null ? tc.getModuleName() : null);
    issueReq.setPriority("HIGH");

    // 获取测试计划的项目ID
    com.uat.module.testplan.entity.TestPlan plan = planMapper.selectById(exec.getTestPlanId());
    var issue = issueService.createFromTestExecution(
        plan.getProjectId(), issueReq, exec.getTestCaseId(), userId
    );
    exec.setIssueId(issue.getId());
}
```

- [ ] **Step 2: 运行 Phase 2 测试，确认未破坏**

```bash
mvn test -Dtest=TestPlanServiceTest
```
预期：3 个测试均 PASS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/module/testplan/TestPlanService.java
git commit -m "feat: auto-create Issue when test execution fails"
```

---

## Task 8：客户反馈前端入口

**Files:**
- Create: `src/api/issue.js`
- Create: `src/views/feedback/FeedbackListView.vue`
- Create: `src/views/feedback/FeedbackSubmitView.vue`
- Modify: `src/router/index.js`
- Modify: `src/views/layout/LayoutView.vue`

- [ ] **Step 1: 创建 Issue API**

```js
// src/api/issue.js
import request from './request'

export const submitFeedback = (projectId, data) =>
  request.post(`/projects/${projectId}/issues/feedback`, data)

export const listIssues = (projectId, params) =>
  request.get(`/projects/${projectId}/issues`, { params })

export const getIssue = (projectId, issueId) =>
  request.get(`/projects/${projectId}/issues/${issueId}`)

export const reviewIssue = (projectId, issueId, data) =>
  request.post(`/projects/${projectId}/issues/${issueId}/review`, data)

export const assignIssue = (projectId, issueId, data) =>
  request.post(`/projects/${projectId}/issues/${issueId}/assign`, data)

export const updateIssueStatus = (projectId, issueId, data) =>
  request.post(`/projects/${projectId}/issues/${issueId}/status`, data)

export const addComment = (projectId, issueId, data) =>
  request.post(`/projects/${projectId}/issues/${issueId}/comments`, data)

export const createIssueFromExecution = (projectId, testCaseId, data) =>
  request.post(`/projects/${projectId}/issues/from-execution`, data, { params: { testCaseId } })
```

- [ ] **Step 2: 创建客户反馈提交页**

```vue
<!-- src/views/feedback/FeedbackSubmitView.vue -->
<template>
  <el-card style="max-width:680px;margin:0 auto">
    <template #header>提交问题反馈</template>
    <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="问题标题" prop="title">
        <el-input v-model="form.title" placeholder="请简要描述问题" />
      </el-form-item>
      <el-form-item label="所属功能">
        <el-input v-model="form.moduleName" placeholder="如：登录功能、支付流程" />
      </el-form-item>
      <el-form-item label="问题描述" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="5"
                  placeholder="请详细描述问题现象，包括操作步骤和预期结果" />
      </el-form-item>
      <el-form-item label="环境信息">
        <el-input v-model="form.envInfo" placeholder="如：Chrome浏览器 / Windows 11 / 移动端iOS" />
      </el-form-item>
      <el-form-item label="优先级">
        <el-radio-group v-model="form.priority">
          <el-radio value="CRITICAL">紧急</el-radio>
          <el-radio value="HIGH">高</el-radio>
          <el-radio value="MEDIUM">中</el-radio>
          <el-radio value="LOW">低</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSubmit">提交反馈</el-button>
        <el-button @click="$router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { submitFeedback } from '@/api/issue'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id
const formRef = ref()
const loading = ref(false)

const form = reactive({
  title: '', description: '', moduleName: '', envInfo: '', priority: 'MEDIUM'
})
const rules = {
  title: [{ required: true, message: '请输入问题标题' }],
  description: [{ required: true, message: '请描述问题现象' }]
}

async function handleSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await submitFeedback(projectId, form)
    ElMessage.success('问题已提交，我们将尽快处理')
    router.push(`/projects/${projectId}/feedback`)
  } finally {
    loading.value = false
  }
}
</script>
```

- [ ] **Step 3: 创建客户反馈列表页**

```vue
<!-- src/views/feedback/FeedbackListView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>我的问题反馈</h3>
      <el-button type="primary"
                 @click="$router.push(`/projects/${projectId}/feedback/submit`)">
        提交新问题
      </el-button>
    </div>

    <el-table :data="issues" border v-loading="loading">
      <el-table-column prop="title" label="问题标题" min-width="200">
        <template #default="{ row }">
          <el-link type="primary"
                   @click="$router.push(`/projects/${projectId}/issues/${row.id}`)">
            {{ row.title }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="moduleName" label="功能模块" width="130" />
      <el-table-column label="优先级" width="90">
        <template #default="{ row }">
          <el-tag :type="priorityType(row.priority)" size="small">
            {{ priorityLabel(row.priority) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="当前状态" width="140">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top:16px" :total="total" v-model:current-page="page"
                   :page-size="20" @current-change="load" layout="total, prev, pager, next" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { listIssues } from '@/api/issue'

const route = useRoute()
const authStore = useAuthStore()
const projectId = route.params.id
const issues = ref([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)

const priorityLabel = (p) => ({ CRITICAL: '紧急', HIGH: '高', MEDIUM: '中', LOW: '低' }[p] || p)
const priorityType = (p) => ({ CRITICAL: 'danger', HIGH: 'danger', MEDIUM: 'warning', LOW: 'info' }[p] || '')

const STATUS_LABELS = {
  PENDING_REVIEW: '待评审', WAITING_REPRODUCE: '待复现',
  WAITING_ASSIGN: '待分配', PENDING_DECISION: '待决策',
  IN_DEV: '开发中', WAITING_VERIFY: '待验证',
  WAITING_CLIENT_CONFIRM: '待你确认', CLOSED: '已关闭', REJECTED: '已驳回'
}
const statusLabel = (s) => STATUS_LABELS[s] || s
const statusType = (s) => ({
  PENDING_REVIEW: 'info', WAITING_REPRODUCE: 'warning',
  WAITING_ASSIGN: 'warning', PENDING_DECISION: 'warning',
  IN_DEV: '', WAITING_VERIFY: '',
  WAITING_CLIENT_CONFIRM: 'success', CLOSED: 'success', REJECTED: 'danger'
}[s] || '')

function formatDate(dt) {
  return dt ? dt.replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  loading.value = true
  try {
    // CLIENT 只看自己的反馈
    const params = { page: page.value, size: 20, source: 'CLIENT_FEEDBACK' }
    if (authStore.role === 'CLIENT') {
      params.reporterId = authStore.userInfo.userId
    }
    const res = await listIssues(projectId, params)
    issues.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
```

- [ ] **Step 4: 更新路由**

在 `src/router/index.js` 的 children 数组中添加：

```js
{ path: 'projects/:id/feedback', component: () => import('@/views/feedback/FeedbackListView.vue') },
{ path: 'projects/:id/feedback/submit', component: () => import('@/views/feedback/FeedbackSubmitView.vue') },
{ path: 'projects/:id/issues', component: () => import('@/views/issue/IssueListView.vue') },
{ path: 'projects/:id/issues/:issueId', component: () => import('@/views/issue/IssueDetailView.vue') },
```

- [ ] **Step 5: 更新侧边栏导航（LayoutView.vue）**

在侧边栏中根据角色显示不同入口：

```vue
<!-- CLIENT 看到"问题反馈"，其他角色看到"缺陷管理" -->
<el-menu-item v-if="authStore.role === 'CLIENT'"
              :index="`/projects/${currentProjectId}/feedback`">
  我的问题反馈
</el-menu-item>
<el-menu-item v-else :index="`/projects/${currentProjectId}/issues`">
  缺陷管理
</el-menu-item>
```

- [ ] **Step 6: 提交**

```bash
git add src/api/issue.js src/views/feedback/ src/router/index.js src/views/layout/LayoutView.vue
git commit -m "feat: add client feedback submit and list views"
```

---

## Task 9：缺陷列表页（内部团队视图）

**Files:**
- Create: `src/views/issue/IssueListView.vue`

- [ ] **Step 1: 创建缺陷列表页**

```vue
<!-- src/views/issue/IssueListView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
      <h3>缺陷管理</h3>
      <div style="display:flex;gap:8px">
        <el-select v-model="filters.issueType" placeholder="全部类型" clearable
                   style="width:130px" @change="load">
          <el-option label="缺陷" value="BUG" />
          <el-option label="需求变更" value="REQUIREMENT_CHANGE" />
        </el-select>
        <el-select v-model="filters.status" placeholder="全部状态" clearable
                   style="width:140px" @change="load">
          <el-option v-for="(label, val) in statusOptions" :key="val" :label="label" :value="val" />
        </el-select>
      </div>
    </div>

    <el-table :data="issues" border v-loading="loading">
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.issueType === 'BUG' ? 'danger' : 'warning'" size="small">
            {{ row.issueType === 'BUG' ? '缺陷' : row.issueType === 'REQUIREMENT_CHANGE' ? '需求变更' : '待评审' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200">
        <template #default="{ row }">
          <el-link type="primary"
                   @click="$router.push(`/projects/${projectId}/issues/${row.id}`)">
            {{ row.title }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="moduleName" label="模块" width="110" />
      <el-table-column label="优先级" width="80">
        <template #default="{ row }">
          <el-tag :type="{ CRITICAL:'danger', HIGH:'danger', MEDIUM:'warning', LOW:'info' }[row.priority]"
                  size="small">
            {{ { CRITICAL:'紧急', HIGH:'高', MEDIUM:'中', LOW:'低' }[row.priority] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="130">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">
            {{ statusOptions[row.status] || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reporterName" label="提交人" width="100" />
      <el-table-column prop="assigneeName" label="处理人" width="100" />
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top:16px" :total="total" v-model:current-page="page"
                   :page-size="20" @current-change="load" layout="total, prev, pager, next" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { listIssues } from '@/api/issue'

const route = useRoute()
const projectId = route.params.id
const issues = ref([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)
const filters = reactive({ issueType: '', status: '' })

const statusOptions = {
  PENDING_REVIEW: '待评审', WAITING_REPRODUCE: '待复现',
  WAITING_ASSIGN: '待分配', PENDING_DECISION: '待决策',
  IN_DEV: '开发中', WAITING_VERIFY: '待验证',
  WAITING_CLIENT_CONFIRM: '待客户确认', CLOSED: '已关闭', REJECTED: '已驳回'
}

const statusTagType = (s) => ({
  PENDING_REVIEW: 'info', WAITING_REPRODUCE: 'warning', WAITING_ASSIGN: 'warning',
  PENDING_DECISION: 'warning', IN_DEV: '', WAITING_VERIFY: '',
  WAITING_CLIENT_CONFIRM: 'success', CLOSED: 'success', REJECTED: 'danger'
}[s] || '')

function formatDate(dt) { return dt ? dt.replace('T', ' ').slice(0, 16) : '' }

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: 20 }
    if (filters.issueType) params.issueType = filters.issueType
    if (filters.status) params.status = filters.status
    const res = await listIssues(projectId, params)
    issues.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
```

- [ ] **Step 2: 提交**

```bash
git add src/views/issue/IssueListView.vue
git commit -m "feat: add issue list view for internal team"
```

---

## Task 10：缺陷详情页（流转操作 + 时间线）

**Files:**
- Create: `src/views/issue/IssueDetailView.vue`
- Create: `src/views/issue/components/StatusTimeline.vue`
- Create: `src/views/issue/components/ReviewDialog.vue`

- [ ] **Step 1: 创建状态时间线组件**

```vue
<!-- src/views/issue/components/StatusTimeline.vue -->
<template>
  <el-timeline>
    <el-timeline-item
      v-for="(item, index) in history"
      :key="index"
      :timestamp="formatDate(item.createdAt)"
      placement="top">
      <el-card shadow="never" style="border:1px solid #e4e7ed">
        <div style="display:flex;align-items:center;gap:8px">
          <el-tag v-if="item.fromStatus" size="small" type="info">
            {{ statusLabel(item.fromStatus) }}
          </el-tag>
          <el-icon v-if="item.fromStatus"><ArrowRight /></el-icon>
          <el-tag size="small" :type="statusTagType(item.toStatus)">
            {{ statusLabel(item.toStatus) }}
          </el-tag>
          <span style="color:#666;font-size:13px;margin-left:8px">
            {{ item.operatorName }}
          </span>
        </div>
        <div v-if="item.remark" style="margin-top:6px;color:#888;font-size:13px">
          {{ item.remark }}
        </div>
      </el-card>
    </el-timeline-item>
  </el-timeline>
</template>

<script setup>
import { ArrowRight } from '@element-plus/icons-vue'

defineProps({ history: { type: Array, default: () => [] } })

const STATUS_LABELS = {
  PENDING_REVIEW: '待评审', WAITING_REPRODUCE: '待复现',
  WAITING_ASSIGN: '待分配', PENDING_DECISION: '待决策',
  IN_DEV: '开发中', WAITING_VERIFY: '待验证',
  WAITING_CLIENT_CONFIRM: '待客户确认', CLOSED: '已关闭', REJECTED: '已驳回'
}
const statusLabel = (s) => STATUS_LABELS[s] || s
const statusTagType = (s) => ({
  PENDING_REVIEW: 'info', WAITING_REPRODUCE: 'warning', WAITING_ASSIGN: 'warning',
  PENDING_DECISION: 'warning', IN_DEV: '', WAITING_VERIFY: '',
  WAITING_CLIENT_CONFIRM: 'success', CLOSED: 'success', REJECTED: 'danger'
}[s] || '')

function formatDate(dt) { return dt ? dt.replace('T', ' ').slice(0, 16) : '' }
</script>
```

- [ ] **Step 2: 创建评审对话框组件**

```vue
<!-- src/views/issue/components/ReviewDialog.vue -->
<template>
  <el-dialog v-model="visible" title="评审问题" width="480px">
    <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="评审结论" prop="decision">
        <el-radio-group v-model="form.decision">
          <el-radio value="BUG">确认为缺陷</el-radio>
          <el-radio value="REQUIREMENT_CHANGE">需求变更</el-radio>
          <el-radio value="REJECTED">驳回</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="form.decision === 'REJECTED'" label="驳回原因" prop="rejectReason">
        <el-input v-model="form.rejectReason" type="textarea" :rows="3"
                  placeholder="请说明驳回原因，该原因将通知给问题提交人" />
      </el-form-item>
      <el-form-item v-if="form.decision === 'REQUIREMENT_CHANGE'" label="变更文档">
        <el-input v-model="form.reqChangeDoc" placeholder="需求变更文档路径（可选）" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">确认评审</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { reviewIssue } from '@/api/issue'

const props = defineProps({ modelValue: Boolean, projectId: [String, Number], issueId: Number })
const emit = defineEmits(['update:modelValue', 'reviewed'])

const visible = computed({ get: () => props.modelValue, set: (v) => emit('update:modelValue', v) })
const formRef = ref()
const loading = ref(false)
const form = reactive({ decision: '', rejectReason: '', reqChangeDoc: '' })
const rules = {
  decision: [{ required: true, message: '请选择评审结论' }],
  rejectReason: [{ required: true, message: '驳回时必须填写原因', trigger: 'blur' }]
}

async function handleSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await reviewIssue(props.projectId, props.issueId, form)
    ElMessage.success('评审完成')
    emit('reviewed')
    visible.value = false
  } finally {
    loading.value = false
  }
}
</script>
```

- [ ] **Step 3: 创建缺陷详情页**

```vue
<!-- src/views/issue/IssueDetailView.vue -->
<template>
  <div v-if="issue">
    <!-- 基本信息 -->
    <el-card style="margin-bottom:16px">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span style="font-weight:bold;font-size:16px">{{ issue.title }}</span>
          <el-tag :type="statusTagType(issue.status)">{{ statusLabel(issue.status) }}</el-tag>
        </div>
      </template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="问题类型">
          {{ issue.issueType === 'BUG' ? '缺陷' : issue.issueType === 'REQUIREMENT_CHANGE' ? '需求变更' : '待分类' }}
        </el-descriptions-item>
        <el-descriptions-item label="来源">
          {{ issue.source === 'CLIENT_FEEDBACK' ? '客户反馈' : '测试执行' }}
        </el-descriptions-item>
        <el-descriptions-item label="优先级">
          {{ { CRITICAL:'紧急', HIGH:'高', MEDIUM:'中', LOW:'低' }[issue.priority] }}
        </el-descriptions-item>
        <el-descriptions-item label="所属模块">{{ issue.moduleName }}</el-descriptions-item>
        <el-descriptions-item label="提交人">{{ issue.reporterName }}</el-descriptions-item>
        <el-descriptions-item label="处理人">{{ issue.assigneeName || '未分配' }}</el-descriptions-item>
        <el-descriptions-item label="问题描述" :span="3">{{ issue.description }}</el-descriptions-item>
        <el-descriptions-item v-if="issue.reproduceSteps" label="复现步骤" :span="3">
          <pre style="margin:0;white-space:pre-wrap">{{ issue.reproduceSteps }}</pre>
        </el-descriptions-item>
        <el-descriptions-item v-if="issue.fixDescription" label="修复说明" :span="3">
          {{ issue.fixDescription }}
        </el-descriptions-item>
        <el-descriptions-item v-if="issue.rejectReason" label="驳回原因" :span="3">
          {{ issue.rejectReason }}
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- 操作区（根据状态和角色动态显示） -->
    <el-card v-if="availableActions.length" style="margin-bottom:16px">
      <template #header>操作</template>
      <div style="display:flex;gap:12px;flex-wrap:wrap">

        <!-- 产品经理评审 -->
        <el-button v-if="availableActions.includes('review')"
                   type="primary" @click="showReview = true">
          评审问题
        </el-button>

        <!-- 测试人员填写复现步骤 -->
        <template v-if="availableActions.includes('reproduce')">
          <el-input v-model="reproduceForm.reproduceSteps" type="textarea" :rows="3"
                    placeholder="填写复现步骤" style="width:400px" />
          <el-input v-model="reproduceForm.envInfo" placeholder="环境信息" style="width:200px" />
          <el-button type="primary" :loading="actionLoading" @click="handleReproduce">
            提交复现结果
          </el-button>
        </template>

        <!-- 产品经理分配开发 -->
        <template v-if="availableActions.includes('assign')">
          <el-select v-model="assigneeId" placeholder="选择开发人员" style="width:180px">
            <el-option v-for="m in developers" :key="m.userId" :label="m.realName" :value="m.userId" />
          </el-select>
          <el-button type="primary" :loading="actionLoading" @click="handleAssign">
            分配给开发
          </el-button>
        </template>

        <!-- 开发人员提交修复 -->
        <template v-if="availableActions.includes('fix')">
          <el-input v-model="fixDescription" type="textarea" :rows="2"
                    placeholder="填写修复说明" style="width:400px" />
          <el-button type="success" :loading="actionLoading" @click="handleFix">
            提交修复
          </el-button>
        </template>

        <!-- 测试人员验证 -->
        <template v-if="availableActions.includes('verify')">
          <el-button type="success" :loading="actionLoading" @click="handleVerifyPass">
            验证通过
          </el-button>
          <el-button type="danger" :loading="actionLoading" @click="handleVerifyFail">
            验证不通过（退回开发）
          </el-button>
        </template>

        <!-- 客户确认 -->
        <template v-if="availableActions.includes('clientConfirm')">
          <el-button type="success" :loading="actionLoading" @click="handleClientConfirm">
            确认已解决，关闭问题
          </el-button>
          <el-button type="warning" :loading="actionLoading" @click="handleClientReject">
            问题未解决，退回
          </el-button>
        </template>
      </div>
    </el-card>

    <!-- 状态历史时间线 -->
    <el-card style="margin-bottom:16px">
      <template #header>处理进展</template>
      <StatusTimeline :history="issue.statusHistory" />
    </el-card>

    <!-- 评论区 -->
    <el-card>
      <template #header>评论</template>
      <div v-for="c in issue.comments" :key="c.id" style="margin-bottom:12px">
        <div style="display:flex;align-items:center;gap:8px;margin-bottom:4px">
          <strong>{{ c.authorName }}</strong>
          <span style="color:#999;font-size:12px">{{ formatDate(c.createdAt) }}</span>
        </div>
        <div style="color:#333;padding-left:4px">{{ c.content }}</div>
        <el-divider style="margin:12px 0" />
      </div>
      <div style="display:flex;gap:8px;margin-top:8px">
        <el-input v-model="newComment" type="textarea" :rows="2" placeholder="添加评论..."
                  style="flex:1" />
        <el-button type="primary" :loading="commentLoading" @click="handleComment">
          发送
        </el-button>
      </div>
    </el-card>

    <!-- 评审对话框 -->
    <ReviewDialog v-model="showReview" :project-id="projectId"
                  :issue-id="issue.id" @reviewed="loadIssue" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { getIssue, assignIssue, updateIssueStatus, addComment } from '@/api/issue'
import { listMembers } from '@/api/project'
import StatusTimeline from './components/StatusTimeline.vue'
import ReviewDialog from './components/ReviewDialog.vue'

const route = useRoute()
const authStore = useAuthStore()
const projectId = route.params.id
const issueId = route.params.issueId

const issue = ref(null)
const developers = ref([])
const showReview = ref(false)
const actionLoading = ref(false)
const commentLoading = ref(false)
const newComment = ref('')
const assigneeId = ref(null)
const fixDescription = ref('')
const reproduceForm = ref({ reproduceSteps: '', envInfo: '' })

const role = computed(() => authStore.role)

// 根据当前状态和角色决定可用操作
const availableActions = computed(() => {
  if (!issue.value) return []
  const status = issue.value.status
  const actions = []

  if (status === 'PENDING_REVIEW' && role.value === 'PRODUCT_MANAGER') actions.push('review')
  if (status === 'WAITING_REPRODUCE' && role.value === 'TESTER') actions.push('reproduce')
  if (['WAITING_ASSIGN', 'PENDING_DECISION'].includes(status) && role.value === 'PRODUCT_MANAGER') actions.push('assign')
  if (status === 'IN_DEV' && role.value === 'DEVELOPER') actions.push('fix')
  if (status === 'WAITING_VERIFY' && role.value === 'TESTER') actions.push('verify')
  if (status === 'WAITING_CLIENT_CONFIRM' && role.value === 'CLIENT') actions.push('clientConfirm')
  return actions
})

const STATUS_LABELS = {
  PENDING_REVIEW: '待评审', WAITING_REPRODUCE: '待复现',
  WAITING_ASSIGN: '待分配', PENDING_DECISION: '待决策',
  IN_DEV: '开发中', WAITING_VERIFY: '待验证',
  WAITING_CLIENT_CONFIRM: '待客户确认', CLOSED: '已关闭', REJECTED: '已驳回'
}
const statusLabel = (s) => STATUS_LABELS[s] || s
const statusTagType = (s) => ({
  PENDING_REVIEW: 'info', WAITING_REPRODUCE: 'warning', WAITING_ASSIGN: 'warning',
  PENDING_DECISION: 'warning', IN_DEV: '', WAITING_VERIFY: '',
  WAITING_CLIENT_CONFIRM: 'success', CLOSED: 'success', REJECTED: 'danger'
}[s] || '')

function formatDate(dt) { return dt ? dt.replace('T', ' ').slice(0, 16) : '' }

async function loadIssue() {
  const res = await getIssue(projectId, issueId)
  issue.value = res.data
}

async function handleReproduce() {
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, {
      status: 'WAITING_ASSIGN',
      reproduceSteps: reproduceForm.value.reproduceSteps,
      envInfo: reproduceForm.value.envInfo
    })
    await loadIssue()
    ElMessage.success('复现步骤已提交')
  } finally { actionLoading.value = false }
}

async function handleAssign() {
  if (!assigneeId.value) { ElMessage.warning('请选择开发人员'); return }
  actionLoading.value = true
  try {
    await assignIssue(projectId, issueId, { assigneeId: assigneeId.value })
    await loadIssue()
    ElMessage.success('已分配给开发人员')
  } finally { actionLoading.value = false }
}

async function handleFix() {
  if (!fixDescription.value) { ElMessage.warning('请填写修复说明'); return }
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, {
      status: 'WAITING_VERIFY', fixDescription: fixDescription.value
    })
    await loadIssue()
    ElMessage.success('修复已提交，等待验证')
  } finally { actionLoading.value = false }
}

async function handleVerifyPass() {
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, { status: 'WAITING_CLIENT_CONFIRM', remark: '测试验证通过' })
    await loadIssue()
    ElMessage.success('验证通过，已通知客户确认')
  } finally { actionLoading.value = false }
}

async function handleVerifyFail() {
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, { status: 'IN_DEV', remark: '验证不通过，退回开发' })
    await loadIssue()
    ElMessage.warning('已退回开发人员重新处理')
  } finally { actionLoading.value = false }
}

async function handleClientConfirm() {
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, { status: 'CLOSED', remark: '客户确认已解决' })
    await loadIssue()
    ElMessage.success('问题已关闭')
  } finally { actionLoading.value = false }
}

async function handleClientReject() {
  actionLoading.value = true
  try {
    await updateIssueStatus(projectId, issueId, { status: 'IN_DEV', remark: '客户反馈问题未解决，退回开发' })
    await loadIssue()
    ElMessage.warning('已退回开发重新处理')
  } finally { actionLoading.value = false }
}

async function handleComment() {
  if (!newComment.value.trim()) return
  commentLoading.value = true
  try {
    await addComment(projectId, issueId, { content: newComment.value })
    newComment.value = ''
    await loadIssue()
  } finally { commentLoading.value = false }
}

onMounted(async () => {
  await loadIssue()
  const membersRes = await listMembers(projectId)
  developers.value = (membersRes.data || []).filter(m => m.projectRole === 'DEVELOPER')
})
</script>
```

- [ ] **Step 4: 提交**

```bash
git add src/views/issue/
git commit -m "feat: add issue detail view with state machine actions and timeline"
```

---

## Task 11：邮件配置异步线程池

**Files:**
- Create: `src/main/java/com/uat/config/AsyncConfig.java`

- [ ] **Step 1: 配置异步线程池**

```java
// src/main/java/com/uat/config/AsyncConfig.java
package com.uat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "mailExecutor")
    public Executor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("mail-");
        executor.initialize();
        return executor;
    }
}
```

- [ ] **Step 2: 在 NotificationService 上指定线程池**

在 `NotificationService.java` 的每个 `@Async` 注解改为：

```java
@Async("mailExecutor")
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/config/AsyncConfig.java src/main/java/com/uat/module/notification/NotificationService.java
git commit -m "feat: configure async thread pool for email notifications"
```

---

## Task 12：运行完整测试并验收

- [ ] **Step 1: 运行后端全部测试**

```bash
cd uat-backend
mvn test
```
预期：所有测试 PASS，包括 Phase 1、Phase 2 的测试

- [ ] **Step 2: 验证状态机完整流转（手动测试）**

启动后端服务：
```bash
mvn spring-boot:run
```

使用 Postman 或 curl 执行以下验证序列：

```bash
# 1. 登录获取 token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# 2. 客户提交反馈（替换 TOKEN 和 PROJECT_ID）
curl -X POST http://localhost:8080/api/projects/1/issues/feedback \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"支付按钮无反应","description":"点击支付后无任何提示","moduleName":"支付模块","priority":"HIGH"}'

# 3. 产品经理评审（替换 ISSUE_ID）
curl -X POST http://localhost:8080/api/projects/1/issues/ISSUE_ID/review \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"decision":"BUG"}'

# 4. 查看状态历史确认流转正确
curl http://localhost:8080/api/projects/1/issues/ISSUE_ID \
  -H "Authorization: Bearer TOKEN"
```

预期：每步状态正确流转，`statusHistory` 中记录每次变更

- [ ] **Step 3: 检查前端编译**

```bash
cd uat-frontend
npm run build
```
预期：构建成功，无报错

- [ ] **Step 4: 提交**

```bash
cd uat-backend
git add .
git commit -m "test: verify all Phase 3 tests pass"

cd ../uat-frontend
git add .
git commit -m "feat: complete Phase 3 issue lifecycle frontend"
```

---

## 状态机完整流转参考

### 缺陷链路（BUG）

```
PENDING_REVIEW
  → [产品经理评审=BUG] → WAITING_REPRODUCE
  → [测试填写复现步骤] → WAITING_ASSIGN
  → [产品经理分配开发] → IN_DEV
  → [开发提交修复]     → WAITING_VERIFY
  → [测试验证通过]     → WAITING_CLIENT_CONFIRM
  → [客户确认]         → CLOSED
  → [测试验证失败/客户不满意] → IN_DEV（退回）
```

### 需求变更链路（REQUIREMENT_CHANGE）

```
PENDING_REVIEW
  → [产品经理评审=需求变更] → PENDING_DECISION
  → [产品经理分配开发]      → IN_DEV
  → [开发完成]              → WAITING_VERIFY
  → [测试验证通过]          → WAITING_CLIENT_CONFIRM
  → [客户确认]              → CLOSED
```

### 驳回链路

```
PENDING_REVIEW → [产品经理驳回] → REJECTED（终态，通知提交人）
```

### 来自测试执行（跳过评审）

```
自动创建 → WAITING_REPRODUCE（直接进入复现阶段）
```

---

## 验收标准

Phase 3 完成后，系统应满足：

- [ ] 客户登录后只看到「我的问题反馈」入口，可提交问题（标题、描述、环境信息、优先级）
- [ ] 客户可查看自己所有问题的状态流转历史和修复说明
- [ ] 提交问题后，产品经理和测试人员收到邮件通知
- [ ] 产品经理可评审问题：标记为缺陷、需求变更、或驳回（驳回须填写原因）
- [ ] 驳回后客户收到邮件通知（含驳回原因）
- [ ] 测试人员可填写复现步骤后提交，流转到「待分配」
- [ ] 产品经理可从项目成员中选择开发人员分配，被分配人收到邮件通知
- [ ] 开发人员填写修复说明提交，测试人员收到验证通知邮件
- [ ] 测试验证通过后，客户收到确认邮件
- [ ] 客户确认后问题关闭；客户驳回则退回开发重新处理
- [ ] 测试执行失败时，自动创建关联缺陷（跳过评审，直接进入复现阶段）
- [ ] 状态变更历史完整记录在时间线中，所有角色可见
- [ ] 评论功能支持各角色在问题下沟通
