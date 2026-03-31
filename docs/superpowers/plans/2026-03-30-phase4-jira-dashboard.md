# UAT平台 Phase 4：Jira 集成与统计看板 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现 Jira 双向同步（平台缺陷 ↔ Jira Issue）和统计看板（项目级质量数据 + 管理层跨项目视图），完成平台全部功能。

**Architecture:** Jira 集成采用"事件触发 + 定时轮询"双模式：关键操作（分配、修复、关闭）立即推送到 Jira；Spring Scheduler 每 5 分钟轮询 Jira 变更并回写平台。统计数据直接在 MySQL 聚合查询，不引入额外数据仓库。看板图表使用 ECharts 渲染。

**Tech Stack:** Spring Boot 3 + Spring Scheduler + Jira REST API（后端）/ Vue 3 + ECharts（前端）

**依赖:** Phase 1-3 全部完成

---

## 文件结构

### 后端新增

```
src/main/java/com/uat/
├── module/
│   ├── jira/
│   │   ├── JiraClient.java              # Jira REST API 封装
│   │   ├── JiraSyncService.java         # 同步逻辑（推送+拉取）
│   │   ├── JiraSyncScheduler.java       # 定时轮询任务
│   │   ├── JiraMappingMapper.java
│   │   └── entity/JiraMapping.java      # 平台Issue ↔ Jira Issue映射
│   ├── stats/
│   │   ├── StatsController.java
│   │   ├── StatsService.java
│   │   └── dto/
│   │       ├── ProjectStatsVO.java
│   │       └── GlobalStatsVO.java
│   └── config/
│       ├── JiraConfigController.java    # Jira配置管理接口
│       ├── JiraConfigService.java
│       ├── JiraConfigMapper.java
│       └── entity/JiraConfig.java      # Jira连接配置（每项目）

src/main/resources/sql/
└── phase4.sql
```

### 前端新增

```
src/
├── api/
│   ├── stats.js
│   └── jiraConfig.js
└── views/
    ├── dashboard/
    │   ├── ProjectDashboardView.vue     # 项目级看板（替换原简单首页）
    │   └── GlobalDashboardView.vue      # 管理层跨项目看板
    └── admin/
        └── JiraConfigView.vue           # Jira集成配置页
```

---

## Task 1：数据库表设计

**Files:**
- Create: `src/main/resources/sql/phase4.sql`

- [ ] **Step 1: 创建 Jira 配置表**

```sql
-- src/main/resources/sql/phase4.sql
USE uat_platform;

CREATE TABLE `jira_config` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`      BIGINT       NOT NULL UNIQUE COMMENT '平台项目ID',
  `jira_server_url` VARCHAR(500) NOT NULL COMMENT 'Jira服务器地址',
  `jira_project_key` VARCHAR(50) NOT NULL COMMENT 'Jira项目Key，如UAT',
  `api_token`       VARCHAR(500) NOT NULL COMMENT 'Jira API Token（加密存储）',
  `username`        VARCHAR(200) NOT NULL COMMENT 'Jira账号邮箱',
  `enabled`         TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用同步',
  `sync_interval`   INT          NOT NULL DEFAULT 5 COMMENT '轮询间隔（分钟）',
  `last_sync_at`    DATETIME     COMMENT '最近一次同步时间',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB COMMENT='Jira集成配置';
```

- [ ] **Step 2: 创建 Jira 映射表**

```sql
CREATE TABLE `jira_mapping` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `issue_id`        BIGINT       NOT NULL UNIQUE COMMENT '平台Issue ID',
  `jira_issue_key`  VARCHAR(100) NOT NULL COMMENT 'Jira Issue Key，如UAT-123',
  `jira_issue_id`   VARCHAR(100) NOT NULL COMMENT 'Jira Issue内部ID',
  `last_synced_at`  DATETIME     COMMENT '最近同步时间',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_issue_id` (`issue_id`),
  KEY `idx_jira_key` (`jira_issue_key`)
) ENGINE=InnoDB COMMENT='平台Issue与Jira Issue映射';
```

- [ ] **Step 3: 提交**

```bash
git add src/main/resources/sql/phase4.sql
git commit -m "feat: add phase4 database schema for jira config and mapping"
```

---

## Task 2：Jira 配置实体与 Mapper

**Files:**
- Create: `src/main/java/com/uat/module/config/entity/JiraConfig.java`
- Create: `src/main/java/com/uat/module/config/JiraConfigMapper.java`
- Create: `src/main/java/com/uat/module/jira/entity/JiraMapping.java`
- Create: `src/main/java/com/uat/module/jira/JiraMappingMapper.java`

- [ ] **Step 1: 创建实体**

```java
// src/main/java/com/uat/module/config/entity/JiraConfig.java
package com.uat.module.config.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("jira_config")
public class JiraConfig {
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
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

```java
// src/main/java/com/uat/module/jira/entity/JiraMapping.java
package com.uat.module.jira.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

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
```

- [ ] **Step 2: 创建 Mapper**

```java
// src/main/java/com/uat/module/config/JiraConfigMapper.java
package com.uat.module.config;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.config.entity.JiraConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface JiraConfigMapper extends BaseMapper<JiraConfig> {}
```

```java
// src/main/java/com/uat/module/jira/JiraMappingMapper.java
package com.uat.module.jira;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.jira.entity.JiraMapping;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface JiraMappingMapper extends BaseMapper<JiraMapping> {}
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/module/config/ src/main/java/com/uat/module/jira/
git commit -m "feat: add JiraConfig and JiraMapping entities and mappers"
```

---

## Task 3：Jira 配置管理接口

**Files:**
- Create: `src/main/java/com/uat/module/config/JiraConfigService.java`
- Create: `src/main/java/com/uat/module/config/JiraConfigController.java`

- [ ] **Step 1: 创建 JiraConfigService**

```java
// src/main/java/com/uat/module/config/JiraConfigService.java
package com.uat.module.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.common.exception.BizException;
import com.uat.module.config.entity.JiraConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JiraConfigService {

    private final JiraConfigMapper configMapper;

    public JiraConfig getByProjectId(Long projectId) {
        return configMapper.selectOne(
            new LambdaQueryWrapper<JiraConfig>().eq(JiraConfig::getProjectId, projectId)
        );
    }

    public JiraConfig saveOrUpdate(Long projectId, JiraConfig req) {
        JiraConfig existing = getByProjectId(projectId);
        if (existing != null) {
            existing.setJiraServerUrl(req.getJiraServerUrl());
            existing.setJiraProjectKey(req.getJiraProjectKey());
            existing.setApiToken(req.getApiToken());
            existing.setUsername(req.getUsername());
            existing.setEnabled(req.getEnabled() != null ? req.getEnabled() : 1);
            existing.setSyncInterval(req.getSyncInterval() != null ? req.getSyncInterval() : 5);
            configMapper.updateById(existing);
            return existing;
        }
        req.setProjectId(projectId);
        if (req.getEnabled() == null) req.setEnabled(1);
        if (req.getSyncInterval() == null) req.setSyncInterval(5);
        configMapper.insert(req);
        return req;
    }

    public void toggleEnabled(Long projectId, boolean enabled) {
        JiraConfig config = getByProjectId(projectId);
        if (config == null) throw new BizException("该项目尚未配置 Jira 集成");
        config.setEnabled(enabled ? 1 : 0);
        configMapper.updateById(config);
    }
}
```

- [ ] **Step 2: 创建 JiraConfigController**

```java
// src/main/java/com/uat/module/config/JiraConfigController.java
package com.uat.module.config;

import com.uat.common.Result;
import com.uat.module.config.entity.JiraConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/jira-config")
@RequiredArgsConstructor
public class JiraConfigController {

    private final JiraConfigService jiraConfigService;

    @GetMapping
    public Result<JiraConfig> get(@PathVariable Long projectId) {
        JiraConfig config = jiraConfigService.getByProjectId(projectId);
        // 脱敏：不返回完整 token
        if (config != null && config.getApiToken() != null) {
            config.setApiToken("****" + config.getApiToken()
                .substring(Math.max(0, config.getApiToken().length() - 4)));
        }
        return Result.ok(config);
    }

    @PostMapping
    public Result<JiraConfig> saveOrUpdate(@PathVariable Long projectId,
                                            @RequestBody JiraConfig req) {
        return Result.ok(jiraConfigService.saveOrUpdate(projectId, req));
    }

    @PutMapping("/toggle")
    public Result<?> toggle(@PathVariable Long projectId, @RequestParam boolean enabled) {
        jiraConfigService.toggleEnabled(projectId, enabled);
        return Result.ok();
    }
}
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/module/config/JiraConfigService.java src/main/java/com/uat/module/config/JiraConfigController.java
git commit -m "feat: add Jira config management API"
```

---

## Task 4：Jira REST API 客户端

**Files:**
- Create: `src/main/java/com/uat/module/jira/JiraClient.java`

- [ ] **Step 1: 在 pom.xml 添加 HttpClient 依赖**

```xml
<dependency>
    <groupId>org.apache.httpcomponents.client5</groupId>
    <artifactId>httpclient5</artifactId>
    <version>5.3.1</version>
</dependency>
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
</dependency>
```

- [ ] **Step 2: 创建 JiraClient**

```java
// src/main/java/com/uat/module/jira/JiraClient.java
package com.uat.module.jira;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uat.module.config.entity.JiraConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

@Slf4j
@Component
public class JiraClient {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 创建 Jira Issue，返回 {key, id}
    public Map<String, String> createIssue(JiraConfig config, String summary,
                                            String description, String priority) {
        try {
            ObjectNode fields = objectMapper.createObjectNode();
            fields.putObject("project").put("key", config.getJiraProjectKey());
            fields.put("summary", summary);
            fields.putObject("issuetype").put("name", "Bug");
            fields.putObject("description")
                  .put("type", "doc").put("version", 1)
                  .putArray("content").addObject()
                  .put("type", "paragraph")
                  .putArray("content").addObject()
                  .put("type", "text").put("text", description != null ? description : "");
            fields.putObject("priority").put("name", mapPriority(priority));

            ObjectNode body = objectMapper.createObjectNode();
            body.set("fields", fields);

            String responseBody = post(config, "/rest/api/3/issue", body.toString());
            JsonNode json = objectMapper.readTree(responseBody);
            return Map.of(
                "key", json.get("key").asText(),
                "id",  json.get("id").asText()
            );
        } catch (Exception e) {
            log.error("Jira createIssue failed: {}", e.getMessage());
            throw new RuntimeException("创建 Jira Issue 失败: " + e.getMessage());
        }
    }

    // 更新 Jira Issue 状态（通过 transition）
    public void transitionIssue(JiraConfig config, String jiraIssueKey, String targetStatus) {
        try {
            // 先查出对应 transition ID
            String transitionsJson = get(config, "/rest/api/3/issue/" + jiraIssueKey + "/transitions");
            JsonNode transitions = objectMapper.readTree(transitionsJson).get("transitions");
            String transitionId = null;
            for (JsonNode t : transitions) {
                if (targetStatus.equalsIgnoreCase(t.get("name").asText())) {
                    transitionId = t.get("id").asText();
                    break;
                }
            }
            if (transitionId == null) {
                log.warn("Jira transition '{}' not found for issue {}", targetStatus, jiraIssueKey);
                return;
            }
            ObjectNode body = objectMapper.createObjectNode();
            body.putObject("transition").put("id", transitionId);
            post(config, "/rest/api/3/issue/" + jiraIssueKey + "/transitions", body.toString());
        } catch (Exception e) {
            log.error("Jira transitionIssue failed: {}", e.getMessage());
        }
    }

    // 更新 Jira Issue 指派人
    public void assignIssue(JiraConfig config, String jiraIssueKey, String jiraAccountId) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("accountId", jiraAccountId);
            put(config, "/rest/api/3/issue/" + jiraIssueKey + "/assignee", body.toString());
        } catch (Exception e) {
            log.error("Jira assignIssue failed: {}", e.getMessage());
        }
    }

    // 获取 Jira Issue 当前状态
    public String getIssueStatus(JiraConfig config, String jiraIssueKey) {
        try {
            String json = get(config, "/rest/api/3/issue/" + jiraIssueKey + "?fields=status");
            JsonNode node = objectMapper.readTree(json);
            return node.at("/fields/status/name").asText();
        } catch (Exception e) {
            log.error("Jira getIssueStatus failed: {}", e.getMessage());
            return null;
        }
    }

    // 获取项目最近更新的 Issues（用于轮询回写）
    public JsonNode searchRecentIssues(JiraConfig config, String updatedAfter) {
        try {
            String jql = String.format(
                "project = %s AND updated >= \"%s\" ORDER BY updated DESC",
                config.getJiraProjectKey(), updatedAfter
            );
            ObjectNode body = objectMapper.createObjectNode();
            body.put("jql", jql);
            body.put("maxResults", 50);
            body.putArray("fields").add("status").add("summary").add("assignee");
            String response = post(config, "/rest/api/3/issue/search", body.toString());
            return objectMapper.readTree(response).get("issues");
        } catch (Exception e) {
            log.error("Jira searchRecentIssues failed: {}", e.getMessage());
            return objectMapper.createArrayNode();
        }
    }

    // ── 私有 HTTP 方法 ─────────────────────────────────────────────
    private String get(JiraConfig config, String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getJiraServerUrl() + path))
                .header("Authorization", basicAuth(config))
                .header("Accept", "application/json")
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String post(JiraConfig config, String path, String jsonBody) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getJiraServerUrl() + path))
                .header("Authorization", basicAuth(config))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String put(JiraConfig config, String path, String jsonBody) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getJiraServerUrl() + path))
                .header("Authorization", basicAuth(config))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String basicAuth(JiraConfig config) {
        String credentials = config.getUsername() + ":" + config.getApiToken();
        return "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private String mapPriority(String priority) {
        return switch (priority) {
            case "CRITICAL" -> "Highest";
            case "HIGH"     -> "High";
            case "LOW"      -> "Low";
            default         -> "Medium";
        };
    }
}
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/module/jira/JiraClient.java pom.xml
git commit -m "feat: add JiraClient for REST API communication"
```

---

## Task 5：Jira 同步 Service

**Files:**
- Create: `src/main/java/com/uat/module/jira/JiraSyncService.java`
- Test: `src/test/java/com/uat/jira/JiraSyncServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/jira/JiraSyncServiceTest.java
package com.uat.jira;

import com.uat.module.config.entity.JiraConfig;
import com.uat.module.issue.entity.Issue;
import com.uat.module.jira.JiraClient;
import com.uat.module.jira.JiraMappingMapper;
import com.uat.module.jira.JiraSyncService;
import com.uat.module.jira.entity.JiraMapping;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class JiraSyncServiceTest {

    @Autowired JiraSyncService jiraSyncService;
    @Autowired JiraMappingMapper mappingMapper;
    @MockBean JiraClient jiraClient;

    private JiraConfig mockConfig() {
        JiraConfig config = new JiraConfig();
        config.setProjectId(1L);
        config.setJiraServerUrl("https://test.atlassian.net");
        config.setJiraProjectKey("UAT");
        config.setUsername("test@test.com");
        config.setApiToken("mock-token");
        config.setEnabled(1);
        return config;
    }

    @Test
    void pushToJira_createsMapping() {
        when(jiraClient.createIssue(any(), any(), any(), any()))
            .thenReturn(Map.of("key", "UAT-42", "id", "10042"));

        Issue issue = new Issue();
        issue.setId(999L);
        issue.setTitle("测试缺陷");
        issue.setDescription("缺陷描述");
        issue.setPriority("HIGH");
        issue.setAssigneeId(1L);

        jiraSyncService.pushToJira(mockConfig(), issue);

        JiraMapping mapping = mappingMapper.selectOne(
            new LambdaQueryWrapper<JiraMapping>().eq(JiraMapping::getIssueId, 999L)
        );
        assertThat(mapping).isNotNull();
        assertThat(mapping.getJiraIssueKey()).isEqualTo("UAT-42");
    }

    @Test
    void pushToJira_skipsIfMappingExists() {
        // 已有映射，不重复创建
        JiraMapping existing = new JiraMapping();
        existing.setIssueId(888L);
        existing.setJiraIssueKey("UAT-10");
        existing.setJiraIssueId("10010");
        mappingMapper.insert(existing);

        Issue issue = new Issue();
        issue.setId(888L);
        issue.setTitle("已存在");
        issue.setPriority("MEDIUM");

        jiraSyncService.pushToJira(mockConfig(), issue);

        verify(jiraClient, never()).createIssue(any(), any(), any(), any());
    }

    @Test
    void syncStatusToJira_callsTransition() {
        JiraMapping mapping = new JiraMapping();
        mapping.setIssueId(777L);
        mapping.setJiraIssueKey("UAT-77");
        mapping.setJiraIssueId("10077");
        mappingMapper.insert(mapping);

        jiraSyncService.syncStatusToJira(mockConfig(), 777L, "WAITING_VERIFY");

        verify(jiraClient).transitionIssue(any(), eq("UAT-77"), eq("In Review"));
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=JiraSyncServiceTest
```
预期：FAIL，`JiraSyncService` 不存在

- [ ] **Step 3: 实现 JiraSyncService**

```java
// src/main/java/com/uat/module/jira/JiraSyncService.java
package com.uat.module.jira;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.config.JiraConfigMapper;
import com.uat.module.config.entity.JiraConfig;
import com.uat.module.issue.IssueMapper;
import com.uat.module.issue.entity.Issue;
import com.uat.module.jira.entity.JiraMapping;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class JiraSyncService {

    private final JiraClient jiraClient;
    private final JiraMappingMapper mappingMapper;
    private final IssueMapper issueMapper;
    private final JiraConfigMapper configMapper;

    // 推送 Issue 到 Jira（创建 Jira Issue）
    @Transactional
    public void pushToJira(JiraConfig config, Issue issue) {
        // 已有映射则跳过
        boolean exists = mappingMapper.selectCount(
            new LambdaQueryWrapper<JiraMapping>().eq(JiraMapping::getIssueId, issue.getId())
        ) > 0;
        if (exists) {
            log.info("Issue {} already has Jira mapping, skip push", issue.getId());
            return;
        }

        Map<String, String> jiraResult = jiraClient.createIssue(
            config, issue.getTitle(), issue.getDescription(), issue.getPriority()
        );

        // 保存映射
        JiraMapping mapping = new JiraMapping();
        mapping.setIssueId(issue.getId());
        mapping.setJiraIssueKey(jiraResult.get("key"));
        mapping.setJiraIssueId(jiraResult.get("id"));
        mapping.setLastSyncedAt(LocalDateTime.now());
        mappingMapper.insert(mapping);

        // 回写 jiraIssueKey 到 Issue 表
        issue.setJiraIssueKey(jiraResult.get("key"));
        issueMapper.updateById(issue);

        log.info("Issue {} pushed to Jira as {}", issue.getId(), jiraResult.get("key"));
    }

    // 平台状态变更 → 同步到 Jira
    public void syncStatusToJira(JiraConfig config, Long issueId, String platformStatus) {
        JiraMapping mapping = mappingMapper.selectOne(
            new LambdaQueryWrapper<JiraMapping>().eq(JiraMapping::getIssueId, issueId)
        );
        if (mapping == null) {
            log.warn("No Jira mapping for issue {}, skip status sync", issueId);
            return;
        }
        String jiraStatus = mapPlatformStatusToJira(platformStatus);
        if (jiraStatus != null) {
            jiraClient.transitionIssue(config, mapping.getJiraIssueKey(), jiraStatus);
            mapping.setLastSyncedAt(LocalDateTime.now());
            mappingMapper.updateById(mapping);
            log.info("Synced issue {} status to Jira: {} -> {}", issueId, platformStatus, jiraStatus);
        }
    }

    // Jira 状态 → 回写平台 Issue 状态（定时轮询调用）
    @Transactional
    public void pullFromJira(JiraConfig config) {
        String updatedAfter = config.getLastSyncAt() != null
            ? config.getLastSyncAt().toString().replace("T", " ").substring(0, 16)
            : "2020-01-01 00:00";

        var jiraIssues = jiraClient.searchRecentIssues(config, updatedAfter);
        if (jiraIssues == null) return;

        jiraIssues.forEach(jiraIssue -> {
            String jiraKey = jiraIssue.get("key").asText();
            String jiraStatus = jiraIssue.at("/fields/status/name").asText();

            JiraMapping mapping = mappingMapper.selectOne(
                new LambdaQueryWrapper<JiraMapping>().eq(JiraMapping::getJiraIssueKey, jiraKey)
            );
            if (mapping == null) return;

            // 将 Jira 状态映射回平台状态并更新
            String platformStatus = mapJiraStatusToPlatform(jiraStatus);
            if (platformStatus != null) {
                Issue issue = issueMapper.selectById(mapping.getIssueId());
                if (issue != null && !platformStatus.equals(issue.getStatus())) {
                    issue.setStatus(platformStatus);
                    issueMapper.updateById(issue);
                    log.info("Pulled Jira status {} -> platform status {} for issue {}",
                        jiraStatus, platformStatus, issue.getId());
                }
            }
            mapping.setLastSyncedAt(LocalDateTime.now());
            mappingMapper.updateById(mapping);
        });

        // 更新最后同步时间
        config.setLastSyncAt(LocalDateTime.now());
        configMapper.updateById(config);
    }

    // 平台状态 → Jira transition 名称映射
    private String mapPlatformStatusToJira(String platformStatus) {
        return switch (platformStatus) {
            case "IN_DEV"                -> "In Progress";
            case "WAITING_VERIFY"        -> "In Review";
            case "WAITING_CLIENT_CONFIRM"-> "Done";
            case "CLOSED"                -> "Done";
            case "REJECTED"              -> "Won't Do";
            default                      -> null;
        };
    }

    // Jira 状态 → 平台状态映射（轮询回写）
    private String mapJiraStatusToPlatform(String jiraStatus) {
        return switch (jiraStatus) {
            case "In Progress" -> "IN_DEV";
            case "In Review"   -> "WAITING_VERIFY";
            case "Done"        -> "WAITING_CLIENT_CONFIRM";
            default            -> null;
        };
    }
}
```

- [ ] **Step 4: 运行测试，确认通过**

```bash
mvn test -Dtest=JiraSyncServiceTest
```
预期：3 个测试均 PASS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/module/jira/JiraSyncService.java src/test/java/com/uat/jira/
git commit -m "feat: add JiraSyncService for bidirectional Jira sync"
```

---

## Task 6：将 Jira 同步接入 IssueService

**Files:**
- Modify: `src/main/java/com/uat/module/issue/IssueService.java`

- [ ] **Step 1: 在 IssueService 注入 JiraSyncService 和 JiraConfigService**

在 `IssueService.java` 顶部的构造注入中添加：

```java
private final JiraSyncService jiraSyncService;
private final com.uat.module.config.JiraConfigService jiraConfigService;
```

- [ ] **Step 2: 在 assign 方法中触发 Jira 推送**

在 `assign` 方法的 `notificationService.notifyIssueAssigned(...)` 之后添加：

```java
// 分配开发时推送到 Jira
try {
    com.uat.module.config.entity.JiraConfig jiraConfig =
        jiraConfigService.getByProjectId(issue.getProjectId());
    if (jiraConfig != null && jiraConfig.getEnabled() == 1) {
        jiraSyncService.pushToJira(jiraConfig, issue);
    }
} catch (Exception e) {
    log.warn("Jira push failed for issue {}: {}", issueId, e.getMessage());
}
```

并在类顶部添加 `import lombok.extern.slf4j.Slf4j;` 和 `@Slf4j`。

- [ ] **Step 3: 在 updateStatus 方法中触发状态同步**

在 `updateStatus` 方法的通知调用之后添加：

```java
// 同步状态到 Jira
try {
    com.uat.module.config.entity.JiraConfig jiraConfig =
        jiraConfigService.getByProjectId(issue.getProjectId());
    if (jiraConfig != null && jiraConfig.getEnabled() == 1) {
        jiraSyncService.syncStatusToJira(jiraConfig, issueId, req.getStatus());
    }
} catch (Exception e) {
    log.warn("Jira status sync failed for issue {}: {}", issueId, e.getMessage());
}
```

- [ ] **Step 4: 运行 Phase 3 测试，确认未破坏**

```bash
mvn test -Dtest=IssueServiceTest
```
预期：5 个测试均 PASS（Jira 调用被 Spring Test 隔离，不影响已有测试）

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/module/issue/IssueService.java
git commit -m "feat: integrate Jira sync into IssueService assign and updateStatus"
```

---

## Task 7：Jira 定时轮询调度器

**Files:**
- Create: `src/main/java/com/uat/module/jira/JiraSyncScheduler.java`

- [ ] **Step 1: 创建调度器**

```java
// src/main/java/com/uat/module/jira/JiraSyncScheduler.java
package com.uat.module.jira;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.config.JiraConfigMapper;
import com.uat.module.config.entity.JiraConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JiraSyncScheduler {

    private final JiraSyncService jiraSyncService;
    private final JiraConfigMapper configMapper;

    // 每 5 分钟轮询一次所有已启用的项目
    @Scheduled(fixedDelay = 5 * 60 * 1000)
    public void pullFromAllProjects() {
        List<JiraConfig> enabledConfigs = configMapper.selectList(
            new LambdaQueryWrapper<JiraConfig>().eq(JiraConfig::getEnabled, 1)
        );
        log.info("Jira sync scheduler running, {} projects to sync", enabledConfigs.size());
        for (JiraConfig config : enabledConfigs) {
            try {
                jiraSyncService.pullFromJira(config);
            } catch (Exception e) {
                log.error("Jira pull failed for project {}: {}", config.getProjectId(), e.getMessage());
            }
        }
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/jira/JiraSyncScheduler.java
git commit -m "feat: add Jira sync scheduler polling every 5 minutes"
```

---

## Task 8：统计数据接口

**Files:**
- Create: `src/main/java/com/uat/module/stats/dto/ProjectStatsVO.java`
- Create: `src/main/java/com/uat/module/stats/dto/GlobalStatsVO.java`
- Create: `src/main/java/com/uat/module/stats/StatsService.java`
- Create: `src/main/java/com/uat/module/stats/StatsController.java`
- Test: `src/test/java/com/uat/stats/StatsServiceTest.java`

- [ ] **Step 1: 创建统计 DTO**

```java
// src/main/java/com/uat/module/stats/dto/ProjectStatsVO.java
package com.uat.module.stats.dto;

import lombok.Data;
import java.util.List;

@Data
public class ProjectStatsVO {
    private Long projectId;
    private String projectName;

    // 用例执行统计
    private int totalCases;
    private int executedCases;
    private int passedCases;
    private int failedCases;
    private double passRate;       // 通过率 0-100

    // 缺陷统计
    private int totalIssues;
    private int openIssues;        // 未关闭
    private int closedIssues;
    private int criticalIssues;    // CRITICAL + HIGH 优先级

    // 缺陷趋势（近14天每日新增/关闭）
    private List<DailyTrend> issueTrend;

    // 缺陷分布
    private List<ModuleDistribution> moduleDistribution;  // 按模块
    private List<StatusDistribution> statusDistribution;  // 按状态
    private List<PriorityDistribution> priorityDistribution; // 按优先级

    // 问题反馈处理率
    private int totalFeedback;
    private int resolvedFeedback;
    private double feedbackResolveRate;

    @Data
    public static class DailyTrend {
        private String date;
        private int created;
        private int closed;
    }

    @Data
    public static class ModuleDistribution {
        private String moduleName;
        private int count;
    }

    @Data
    public static class StatusDistribution {
        private String status;
        private int count;
    }

    @Data
    public static class PriorityDistribution {
        private String priority;
        private int count;
    }
}
```

```java
// src/main/java/com/uat/module/stats/dto/GlobalStatsVO.java
package com.uat.module.stats.dto;

import lombok.Data;
import java.util.List;

@Data
public class GlobalStatsVO {
    private int totalProjects;
    private int activeProjects;
    private List<ProjectSummary> projectSummaries;

    @Data
    public static class ProjectSummary {
        private Long projectId;
        private String projectName;
        private String clientName;
        private String status;
        private double passRate;
        private int totalIssues;
        private int openIssues;
        private double issueDensity;     // 缺陷密度：缺陷数/用例数
        private double avgFixDuration;   // 平均修复时长（小时）
        private double avgVerifyDuration;// 平均验证时长（小时）
    }
}
```

- [ ] **Step 2: 写失败测试**

```java
// src/test/java/com/uat/stats/StatsServiceTest.java
package com.uat.stats;

import com.uat.module.stats.StatsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class StatsServiceTest {

    @Autowired StatsService statsService;

    @Test
    void getProjectStats_returnsVO() {
        var stats = statsService.getProjectStats(1L);
        assertThat(stats).isNotNull();
        assertThat(stats.getProjectId()).isEqualTo(1L);
        assertThat(stats.getPassRate()).isBetween(0.0, 100.0);
        assertThat(stats.getIssueTrend()).isNotNull();
        assertThat(stats.getIssueTrend()).hasSizeLessThanOrEqualTo(14);
    }

    @Test
    void getGlobalStats_returnsAllProjects() {
        var stats = statsService.getGlobalStats();
        assertThat(stats).isNotNull();
        assertThat(stats.getTotalProjects()).isGreaterThanOrEqualTo(0);
        assertThat(stats.getProjectSummaries()).isNotNull();
    }
}
```

- [ ] **Step 3: 运行测试，确认失败**

```bash
mvn test -Dtest=StatsServiceTest
```
预期：FAIL，`StatsService` 不存在

- [ ] **Step 4: 实现 StatsService**

```java
// src/main/java/com/uat/module/stats/StatsService.java
package com.uat.module.stats;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.issue.IssueMapper;
import com.uat.module.issue.entity.Issue;
import com.uat.module.project.ProjectMapper;
import com.uat.module.project.entity.Project;
import com.uat.module.stats.dto.GlobalStatsVO;
import com.uat.module.stats.dto.ProjectStatsVO;
import com.uat.module.testplan.TestExecutionMapper;
import com.uat.module.testplan.TestPlanMapper;
import com.uat.module.testplan.entity.TestExecution;
import com.uat.module.testplan.entity.TestPlan;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final ProjectMapper projectMapper;
    private final IssueMapper issueMapper;
    private final TestPlanMapper testPlanMapper;
    private final TestExecutionMapper executionMapper;

    public ProjectStatsVO getProjectStats(Long projectId) {
        Project project = projectMapper.selectById(projectId);
        ProjectStatsVO vo = new ProjectStatsVO();
        vo.setProjectId(projectId);
        vo.setProjectName(project != null ? project.getName() : "");

        // ── 用例执行统计 ─────────────────────────────────────────
        List<Long> planIds = testPlanMapper.selectList(
            new LambdaQueryWrapper<TestPlan>().eq(TestPlan::getProjectId, projectId)
        ).stream().map(TestPlan::getId).toList();

        if (!planIds.isEmpty()) {
            List<TestExecution> executions = executionMapper.selectList(
                new LambdaQueryWrapper<TestExecution>().in(TestExecution::getTestPlanId, planIds)
            );
            vo.setTotalCases(executions.size());
            vo.setExecutedCases((int) executions.stream()
                .filter(e -> !"PENDING".equals(e.getResult())).count());
            vo.setPassedCases((int) executions.stream()
                .filter(e -> "PASS".equals(e.getResult())).count());
            vo.setFailedCases((int) executions.stream()
                .filter(e -> "FAIL".equals(e.getResult())).count());
            vo.setPassRate(vo.getTotalCases() == 0 ? 0.0 :
                Math.round((double) vo.getPassedCases() / vo.getTotalCases() * 10000) / 100.0);
        }

        // ── 缺陷统计 ─────────────────────────────────────────────
        List<Issue> issues = issueMapper.selectList(
            new LambdaQueryWrapper<Issue>().eq(Issue::getProjectId, projectId)
        );
        vo.setTotalIssues(issues.size());
        vo.setClosedIssues((int) issues.stream()
            .filter(i -> "CLOSED".equals(i.getStatus()) || "REJECTED".equals(i.getStatus())).count());
        vo.setOpenIssues(vo.getTotalIssues() - vo.getClosedIssues());
        vo.setCriticalIssues((int) issues.stream()
            .filter(i -> "CRITICAL".equals(i.getPriority()) || "HIGH".equals(i.getPriority()))
            .filter(i -> !"CLOSED".equals(i.getStatus()) && !"REJECTED".equals(i.getStatus()))
            .count());

        // ── 客户反馈处理率 ────────────────────────────────────────
        List<Issue> feedbacks = issues.stream()
            .filter(i -> "CLIENT_FEEDBACK".equals(i.getSource())).toList();
        vo.setTotalFeedback(feedbacks.size());
        vo.setResolvedFeedback((int) feedbacks.stream()
            .filter(i -> "CLOSED".equals(i.getStatus()) || "REJECTED".equals(i.getStatus())).count());
        vo.setFeedbackResolveRate(vo.getTotalFeedback() == 0 ? 0.0 :
            Math.round((double) vo.getResolvedFeedback() / vo.getTotalFeedback() * 10000) / 100.0);

        // ── 缺陷趋势（近14天） ────────────────────────────────────
        vo.setIssueTrend(buildTrend(issues));

        // ── 缺陷分布 ─────────────────────────────────────────────
        vo.setModuleDistribution(issues.stream()
            .filter(i -> i.getModuleName() != null)
            .collect(Collectors.groupingBy(Issue::getModuleName, Collectors.counting()))
            .entrySet().stream().map(e -> {
                ProjectStatsVO.ModuleDistribution d = new ProjectStatsVO.ModuleDistribution();
                d.setModuleName(e.getKey());
                d.setCount(e.getValue().intValue());
                return d;
            }).sorted(Comparator.comparingInt(ProjectStatsVO.ModuleDistribution::getCount).reversed())
            .toList());

        vo.setStatusDistribution(issues.stream()
            .collect(Collectors.groupingBy(Issue::getStatus, Collectors.counting()))
            .entrySet().stream().map(e -> {
                ProjectStatsVO.StatusDistribution d = new ProjectStatsVO.StatusDistribution();
                d.setStatus(e.getKey());
                d.setCount(e.getValue().intValue());
                return d;
            }).toList());

        vo.setPriorityDistribution(issues.stream()
            .filter(i -> i.getPriority() != null)
            .collect(Collectors.groupingBy(Issue::getPriority, Collectors.counting()))
            .entrySet().stream().map(e -> {
                ProjectStatsVO.PriorityDistribution d = new ProjectStatsVO.PriorityDistribution();
                d.setPriority(e.getKey());
                d.setCount(e.getValue().intValue());
                return d;
            }).toList());

        return vo;
    }

    public GlobalStatsVO getGlobalStats() {
        GlobalStatsVO vo = new GlobalStatsVO();
        List<Project> projects = projectMapper.selectList(null);
        vo.setTotalProjects(projects.size());
        vo.setActiveProjects((int) projects.stream()
            .filter(p -> "ACTIVE".equals(p.getStatus())).count());

        vo.setProjectSummaries(projects.stream().map(p -> {
            GlobalStatsVO.ProjectSummary summary = new GlobalStatsVO.ProjectSummary();
            summary.setProjectId(p.getId());
            summary.setProjectName(p.getName());
            summary.setClientName(p.getClientName());
            summary.setStatus(p.getStatus());

            ProjectStatsVO ps = getProjectStats(p.getId());
            summary.setPassRate(ps.getPassRate());
            summary.setTotalIssues(ps.getTotalIssues());
            summary.setOpenIssues(ps.getOpenIssues());
            summary.setIssueDensity(ps.getTotalCases() == 0 ? 0.0 :
                Math.round((double) ps.getTotalIssues() / ps.getTotalCases() * 100) / 100.0);
            summary.setAvgFixDuration(calcAvgFixDuration(p.getId()));
            summary.setAvgVerifyDuration(calcAvgVerifyDuration(p.getId()));
            return summary;
        }).toList());

        return vo;
    }

    // ── 私有辅助方法 ──────────────────────────────────────────────
    private List<ProjectStatsVO.DailyTrend> buildTrend(List<Issue> issues) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        List<ProjectStatsVO.DailyTrend> trend = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();

            int created = (int) issues.stream()
                .filter(iss -> iss.getCreatedAt() != null
                    && !iss.getCreatedAt().isBefore(start)
                    && iss.getCreatedAt().isBefore(end))
                .count();
            int closed = (int) issues.stream()
                .filter(iss -> "CLOSED".equals(iss.getStatus())
                    && iss.getUpdatedAt() != null
                    && !iss.getUpdatedAt().isBefore(start)
                    && iss.getUpdatedAt().isBefore(end))
                .count();

            ProjectStatsVO.DailyTrend dt = new ProjectStatsVO.DailyTrend();
            dt.setDate(date.format(fmt));
            dt.setCreated(created);
            dt.setClosed(closed);
            trend.add(dt);
        }
        return trend;
    }

    private double calcAvgFixDuration(Long projectId) {
        // 从 IN_DEV → WAITING_VERIFY 的时间差均值
        // 简化实现：用 updatedAt - createdAt 近似，实际可从状态历史精确计算
        List<Issue> fixed = issueMapper.selectList(
            new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .in(Issue::getStatus, List.of("WAITING_VERIFY", "WAITING_CLIENT_CONFIRM", "CLOSED"))
                .isNotNull(Issue::getAssigneeId)
        );
        if (fixed.isEmpty()) return 0.0;
        double avgHours = fixed.stream()
            .filter(i -> i.getCreatedAt() != null && i.getUpdatedAt() != null)
            .mapToLong(i -> java.time.Duration.between(i.getCreatedAt(), i.getUpdatedAt()).toHours())
            .average().orElse(0.0);
        return Math.round(avgHours * 10) / 10.0;
    }

    private double calcAvgVerifyDuration(Long projectId) {
        List<Issue> verified = issueMapper.selectList(
            new LambdaQueryWrapper<Issue>()
                .eq(Issue::getProjectId, projectId)
                .in(Issue::getStatus, List.of("WAITING_CLIENT_CONFIRM", "CLOSED"))
        );
        if (verified.isEmpty()) return 0.0;
        double avgHours = verified.stream()
            .filter(i -> i.getCreatedAt() != null && i.getUpdatedAt() != null)
            .mapToLong(i -> java.time.Duration.between(i.getCreatedAt(), i.getUpdatedAt()).toHours())
            .average().orElse(0.0);
        return Math.round(avgHours * 10) / 10.0;
    }
}
```

- [ ] **Step 5: 创建 StatsController**

```java
// src/main/java/com/uat/module/stats/StatsController.java
package com.uat.module.stats;

import com.uat.common.Result;
import com.uat.module.stats.dto.GlobalStatsVO;
import com.uat.module.stats.dto.ProjectStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/projects/{projectId}")
    public Result<ProjectStatsVO> projectStats(@PathVariable Long projectId) {
        return Result.ok(statsService.getProjectStats(projectId));
    }

    @GetMapping("/global")
    public Result<GlobalStatsVO> globalStats() {
        return Result.ok(statsService.getGlobalStats());
    }
}
```

- [ ] **Step 6: 运行测试，确认通过**

```bash
mvn test -Dtest=StatsServiceTest
```
预期：2 个测试均 PASS

- [ ] **Step 7: 提交**

```bash
git add src/main/java/com/uat/module/stats/ src/test/java/com/uat/stats/
git commit -m "feat: add StatsService and StatsController for project and global metrics"
```

---

## Task 9：前端统计 API 与项目级看板

**Files:**
- Create: `src/api/stats.js`
- Create: `src/api/jiraConfig.js`
- Create: `src/views/dashboard/ProjectDashboardView.vue`
- Modify: `src/router/index.js`

- [ ] **Step 1: 创建统计 API**

```js
// src/api/stats.js
import request from './request'

export const getProjectStats = (projectId) =>
  request.get(`/stats/projects/${projectId}`)

export const getGlobalStats = () =>
  request.get('/stats/global')
```

```js
// src/api/jiraConfig.js
import request from './request'

export const getJiraConfig = (projectId) =>
  request.get(`/projects/${projectId}/jira-config`)

export const saveJiraConfig = (projectId, data) =>
  request.post(`/projects/${projectId}/jira-config`, data)

export const toggleJiraSync = (projectId, enabled) =>
  request.put(`/projects/${projectId}/jira-config/toggle`, null, { params: { enabled } })
```

- [ ] **Step 2: 创建项目级看板**

```vue
<!-- src/views/dashboard/ProjectDashboardView.vue -->
<template>
  <div v-loading="loading">
    <!-- 顶部指标卡 -->
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="6" v-for="card in metricCards" :key="card.label">
        <el-card shadow="hover">
          <div style="text-align:center;padding:8px 0">
            <div :style="`font-size:32px;font-weight:bold;color:${card.color}`">
              {{ card.value }}
            </div>
            <div style="color:#666;margin-top:6px;font-size:13px">{{ card.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-bottom:20px">
      <!-- 用例执行进度 -->
      <el-col :span="8">
        <el-card>
          <template #header>用例执行进度</template>
          <div style="text-align:center;padding:16px 0">
            <el-progress type="dashboard" :percentage="stats.passRate"
                         :color="progressColor" :width="160">
              <template #default>
                <div style="font-size:22px;font-weight:bold">{{ stats.passRate }}%</div>
                <div style="font-size:12px;color:#999">通过率</div>
              </template>
            </el-progress>
            <div style="margin-top:12px;display:flex;justify-content:center;gap:24px">
              <div style="text-align:center">
                <div style="font-size:18px;font-weight:bold">{{ stats.executedCases }}/{{ stats.totalCases }}</div>
                <div style="font-size:12px;color:#999">已执行</div>
              </div>
              <div style="text-align:center">
                <div style="font-size:18px;font-weight:bold;color:#67c23a">{{ stats.passedCases }}</div>
                <div style="font-size:12px;color:#999">通过</div>
              </div>
              <div style="text-align:center">
                <div style="font-size:18px;font-weight:bold;color:#f56c6c">{{ stats.failedCases }}</div>
                <div style="font-size:12px;color:#999">失败</div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 缺陷优先级分布 -->
      <el-col :span="8">
        <el-card>
          <template #header>缺陷优先级分布</template>
          <div ref="priorityChart" style="height:200px" />
        </el-card>
      </el-col>

      <!-- 缺陷状态分布 -->
      <el-col :span="8">
        <el-card>
          <template #header>缺陷状态分布</template>
          <div ref="statusChart" style="height:200px" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 缺陷趋势 -->
    <el-card style="margin-bottom:20px">
      <template #header>近14天缺陷趋势</template>
      <div ref="trendChart" style="height:240px" />
    </el-card>

    <!-- 模块缺陷分布 -->
    <el-card>
      <template #header>模块缺陷分布</template>
      <div ref="moduleChart" style="height:200px" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { getProjectStats } from '@/api/stats'

const route = useRoute()
const projectId = route.params.id
const loading = ref(false)
const stats = ref({
  passRate: 0, totalCases: 0, executedCases: 0, passedCases: 0, failedCases: 0,
  totalIssues: 0, openIssues: 0, closedIssues: 0, criticalIssues: 0,
  totalFeedback: 0, feedbackResolveRate: 0, issueTrend: [],
  moduleDistribution: [], statusDistribution: [], priorityDistribution: []
})

const trendChart = ref(null)
const priorityChart = ref(null)
const statusChart = ref(null)
const moduleChart = ref(null)

const progressColor = computed(() => {
  if (stats.value.passRate >= 80) return '#67c23a'
  if (stats.value.passRate >= 60) return '#e6a23c'
  return '#f56c6c'
})

const metricCards = computed(() => [
  { label: '总缺陷', value: stats.value.totalIssues, color: '#409eff' },
  { label: '待处理', value: stats.value.openIssues, color: '#e6a23c' },
  { label: '高优缺陷', value: stats.value.criticalIssues, color: '#f56c6c' },
  { label: '反馈处理率', value: stats.value.feedbackResolveRate + '%', color: '#67c23a' }
])

const PRIORITY_LABELS = { CRITICAL: '紧急', HIGH: '高', MEDIUM: '中', LOW: '低' }
const STATUS_LABELS = {
  PENDING_REVIEW: '待评审', WAITING_REPRODUCE: '待复现', WAITING_ASSIGN: '待分配',
  PENDING_DECISION: '待决策', IN_DEV: '开发中', WAITING_VERIFY: '待验证',
  WAITING_CLIENT_CONFIRM: '待确认', CLOSED: '已关闭', REJECTED: '已驳回'
}

function initCharts() {
  // 趋势图
  const trend = echarts.init(trendChart.value)
  trend.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增', '关闭'] },
    xAxis: { type: 'category', data: stats.value.issueTrend.map(d => d.date) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '新增', type: 'line', smooth: true, data: stats.value.issueTrend.map(d => d.created),
        itemStyle: { color: '#f56c6c' }, areaStyle: { opacity: 0.1 } },
      { name: '关闭', type: 'line', smooth: true, data: stats.value.issueTrend.map(d => d.closed),
        itemStyle: { color: '#67c23a' }, areaStyle: { opacity: 0.1 } }
    ]
  })

  // 优先级饼图
  const priority = echarts.init(priorityChart.value)
  priority.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', right: 10, top: 'center' },
    series: [{
      type: 'pie', radius: ['40%', '70%'], center: ['40%', '50%'],
      data: stats.value.priorityDistribution.map(d => ({
        name: PRIORITY_LABELS[d.priority] || d.priority, value: d.count
      })),
      itemStyle: { borderRadius: 4 }
    }]
  })

  // 状态饼图
  const status = echarts.init(statusChart.value)
  status.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', right: 0, top: 'center', textStyle: { fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['40%', '70%'], center: ['35%', '50%'],
      data: stats.value.statusDistribution.map(d => ({
        name: STATUS_LABELS[d.status] || d.status, value: d.count
      })),
      itemStyle: { borderRadius: 4 }
    }]
  })

  // 模块条形图
  const module = echarts.init(moduleChart.value)
  const sortedModules = [...stats.value.moduleDistribution]
    .sort((a, b) => b.count - a.count).slice(0, 10)
  module.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: sortedModules.map(d => d.moduleName) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar', data: sortedModules.map(d => d.count),
      itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] }
    }]
  })
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getProjectStats(projectId)
    stats.value = res.data
    await nextTick()
    initCharts()
  } finally {
    loading.value = false
  }
})
</script>
```

- [ ] **Step 3: 更新路由（将项目首页指向新看板）**

在 `src/router/index.js` 中，将现有的 `DashboardView` 路由替换为项目级看板，并增加管理层看板：

```js
// 修改原有首页路由
{ path: '', component: () => import('@/views/dashboard/ProjectDashboardView.vue') },
// 新增管理层全局看板（仅 QA_MANAGER 可访问）
{
  path: 'global-dashboard',
  component: () => import('@/views/dashboard/GlobalDashboardView.vue'),
  meta: { roles: ['SUPER_ADMIN', 'QA_MANAGER'] }
},
// 新增 Jira 配置页
{
  path: 'projects/:id/jira-config',
  component: () => import('@/views/admin/JiraConfigView.vue'),
  meta: { roles: ['SUPER_ADMIN', 'PROJECT_MANAGER'] }
},
```

- [ ] **Step 4: 提交**

```bash
git add src/api/stats.js src/api/jiraConfig.js src/views/dashboard/ProjectDashboardView.vue src/router/index.js
git commit -m "feat: add project dashboard with ECharts metrics and trend charts"
```

---

## Task 10：管理层全局看板

**Files:**
- Create: `src/views/dashboard/GlobalDashboardView.vue`
- Modify: `src/views/layout/LayoutView.vue`

- [ ] **Step 1: 创建全局看板**

```vue
<!-- src/views/dashboard/GlobalDashboardView.vue -->
<template>
  <div v-loading="loading">
    <!-- 顶部汇总 -->
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="6">
        <el-card shadow="hover">
          <div style="text-align:center;padding:8px 0">
            <div style="font-size:32px;font-weight:bold;color:#409eff">{{ stats.totalProjects }}</div>
            <div style="color:#666;margin-top:6px">总项目数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div style="text-align:center;padding:8px 0">
            <div style="font-size:32px;font-weight:bold;color:#67c23a">{{ stats.activeProjects }}</div>
            <div style="color:#666;margin-top:6px">进行中项目</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div style="text-align:center;padding:8px 0">
            <div style="font-size:32px;font-weight:bold;color:#e6a23c">
              {{ totalOpenIssues }}
            </div>
            <div style="color:#666;margin-top:6px">全局待处理缺陷</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div style="text-align:center;padding:8px 0">
            <div style="font-size:32px;font-weight:bold;color:#409eff">
              {{ avgPassRate }}%
            </div>
            <div style="color:#666;margin-top:6px">平均 UAT 通过率</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 项目通过率对比 -->
    <el-card style="margin-bottom:20px">
      <template #header>各项目 UAT 通过率对比</template>
      <div ref="passRateChart" style="height:260px" />
    </el-card>

    <!-- 项目详情表格 -->
    <el-card>
      <template #header>项目质量概览</template>
      <el-table :data="stats.projectSummaries" border>
        <el-table-column prop="projectName" label="项目名称" min-width="150" />
        <el-table-column prop="clientName" label="客户" width="130" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="{ PREPARING:'info', ACTIVE:'success', COMPLETED:'', ARCHIVED:'warning' }[row.status]"
                    size="small">
              {{ { PREPARING:'准备中', ACTIVE:'进行中', COMPLETED:'已完成', ARCHIVED:'已归档' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="通过率" width="130">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-progress :percentage="row.passRate" :show-text="false" style="flex:1"
                           :color="row.passRate >= 80 ? '#67c23a' : row.passRate >= 60 ? '#e6a23c' : '#f56c6c'" />
              <span style="font-size:13px;width:40px">{{ row.passRate }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="缺陷总数" width="90" align="center">
          <template #default="{ row }">{{ row.totalIssues }}</template>
        </el-table-column>
        <el-table-column label="待处理" width="80" align="center">
          <template #default="{ row }">
            <span :style="row.openIssues > 0 ? 'color:#f56c6c;font-weight:bold' : ''">
              {{ row.openIssues }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="缺陷密度" width="90" align="center">
          <template #default="{ row }">{{ row.issueDensity }}</template>
        </el-table-column>
        <el-table-column label="平均修复时长" width="120" align="center">
          <template #default="{ row }">{{ row.avgFixDuration }}h</template>
        </el-table-column>
        <el-table-column label="平均验证时长" width="120" align="center">
          <template #default="{ row }">{{ row.avgVerifyDuration }}h</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getGlobalStats } from '@/api/stats'

const loading = ref(false)
const stats = ref({ totalProjects: 0, activeProjects: 0, projectSummaries: [] })
const passRateChart = ref(null)

const totalOpenIssues = computed(() =>
  stats.value.projectSummaries.reduce((sum, p) => sum + p.openIssues, 0)
)
const avgPassRate = computed(() => {
  const list = stats.value.projectSummaries.filter(p => p.totalIssues > 0)
  if (!list.length) return 0
  return Math.round(list.reduce((sum, p) => sum + p.passRate, 0) / list.length * 10) / 10
})

function initCharts() {
  const chart = echarts.init(passRateChart.value)
  const projects = stats.value.projectSummaries
  chart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: projects.map(p => p.projectName),
             axisLabel: { rotate: 30, interval: 0 } },
    yAxis: { type: 'value', min: 0, max: 100,
             axisLabel: { formatter: '{value}%' } },
    series: [{
      type: 'bar',
      data: projects.map(p => ({
        value: p.passRate,
        itemStyle: {
          color: p.passRate >= 80 ? '#67c23a' : p.passRate >= 60 ? '#e6a23c' : '#f56c6c',
          borderRadius: [4, 4, 0, 0]
        }
      })),
      label: { show: true, position: 'top', formatter: '{c}%' }
    }]
  })
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getGlobalStats()
    stats.value = res.data
    await nextTick()
    initCharts()
  } finally {
    loading.value = false
  }
})
</script>
```

- [ ] **Step 2: 在侧边栏为管理层添加全局看板入口**

在 `src/views/layout/LayoutView.vue` 的菜单中添加：

```vue
<el-menu-item
  v-if="['SUPER_ADMIN', 'QA_MANAGER'].includes(authStore.role)"
  index="/global-dashboard">
  管理层看板
</el-menu-item>
```

- [ ] **Step 3: 提交**

```bash
git add src/views/dashboard/GlobalDashboardView.vue src/views/layout/LayoutView.vue
git commit -m "feat: add global dashboard with cross-project quality overview"
```

---

## Task 11：Jira 配置前端页面

**Files:**
- Create: `src/views/admin/JiraConfigView.vue`
- Modify: `src/views/layout/LayoutView.vue`

- [ ] **Step 1: 创建 Jira 配置页**

```vue
<!-- src/views/admin/JiraConfigView.vue -->
<template>
  <el-card style="max-width:680px;margin:0 auto">
    <template #header>
      <div style="display:flex;justify-content:space-between;align-items:center">
        <span>Jira 集成配置</span>
        <el-switch v-if="form.id" v-model="syncEnabled"
                   active-text="同步已启用" inactive-text="同步已暂停"
                   @change="handleToggle" />
      </div>
    </template>

    <el-alert v-if="form.id" type="info" :closable="false" style="margin-bottom:20px">
      <template #title>
        Jira 同步已配置。平台缺陷在产品经理分配时自动推送到 Jira，
        每 {{ form.syncInterval }} 分钟从 Jira 拉取状态变更。
        最近同步：{{ form.lastSyncAt || '尚未同步' }}
      </template>
    </el-alert>

    <el-form :model="form" :rules="rules" ref="formRef" label-width="140px">
      <el-form-item label="Jira 服务器地址" prop="jiraServerUrl">
        <el-input v-model="form.jiraServerUrl"
                  placeholder="如：https://yourcompany.atlassian.net" />
      </el-form-item>
      <el-form-item label="Jira 项目 Key" prop="jiraProjectKey">
        <el-input v-model="form.jiraProjectKey" placeholder="如：UAT" />
      </el-form-item>
      <el-form-item label="Jira 账号邮箱" prop="username">
        <el-input v-model="form.username" placeholder="用于认证的 Jira 账号" />
      </el-form-item>
      <el-form-item label="API Token" prop="apiToken">
        <el-input v-model="form.apiToken" type="password" show-password
                  placeholder="在 Jira 账户设置中生成 API Token" />
      </el-form-item>
      <el-form-item label="轮询间隔（分钟）">
        <el-input-number v-model="form.syncInterval" :min="1" :max="60" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSave">保存配置</el-button>
        <el-button @click="handleTest" :loading="testing">连接测试</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getJiraConfig, saveJiraConfig, toggleJiraSync } from '@/api/jiraConfig'

const route = useRoute()
const projectId = route.params.id
const formRef = ref()
const loading = ref(false)
const testing = ref(false)

const form = reactive({
  id: null, jiraServerUrl: '', jiraProjectKey: '',
  username: '', apiToken: '', syncInterval: 5,
  enabled: 1, lastSyncAt: null
})

const syncEnabled = computed({
  get: () => form.enabled === 1,
  set: (v) => { form.enabled = v ? 1 : 0 }
})

const rules = {
  jiraServerUrl: [{ required: true, message: '请输入 Jira 服务器地址' }],
  jiraProjectKey: [{ required: true, message: '请输入 Jira 项目 Key' }],
  username: [{ required: true, message: '请输入 Jira 账号' }],
  apiToken: [{ required: true, message: '请输入 API Token' }]
}

async function handleSave() {
  await formRef.value.validate()
  loading.value = true
  try {
    await saveJiraConfig(projectId, form)
    ElMessage.success('Jira 配置已保存')
    await load()
  } finally {
    loading.value = false
  }
}

async function handleToggle(val) {
  await toggleJiraSync(projectId, val)
  ElMessage.success(val ? 'Jira 同步已启用' : 'Jira 同步已暂停')
}

async function handleTest() {
  if (!form.jiraServerUrl || !form.apiToken) {
    ElMessage.warning('请先填写并保存配置')
    return
  }
  testing.value = true
  try {
    // 简单测试：尝试获取配置（实际可增加专门的测试连接接口）
    ElMessage.info('连接测试功能依赖实际 Jira 服务，请确认配置信息后保存并观察同步日志')
  } finally {
    testing.value = false
  }
}

async function load() {
  const res = await getJiraConfig(projectId)
  if (res.data) Object.assign(form, res.data)
}

onMounted(load)
</script>
```

- [ ] **Step 2: 在侧边栏添加 Jira 配置入口**

在 `src/views/layout/LayoutView.vue` 中，在项目管理相关菜单里添加：

```vue
<el-menu-item
  v-if="['SUPER_ADMIN', 'PROJECT_MANAGER'].includes(authStore.role) && currentProjectId"
  :index="`/projects/${currentProjectId}/jira-config`">
  Jira 集成配置
</el-menu-item>
```

- [ ] **Step 3: 提交**

```bash
git add src/views/admin/JiraConfigView.vue src/views/layout/LayoutView.vue
git commit -m "feat: add Jira config management frontend page"
```

---

## Task 12：运行完整测试套件并验收

- [ ] **Step 1: 运行后端全部测试**

```bash
cd uat-backend
mvn test
```
预期：所有测试 PASS，包括 Phase 1-3 测试

- [ ] **Step 2: 检查前端构建**

```bash
cd uat-frontend
npm run build
```
预期：构建成功，无报错

- [ ] **Step 3: 端对端手动验收（Jira 沙箱环境）**

若有 Jira 测试环境，执行以下验证：

```bash
# 1. 配置 Jira 集成（通过前端配置页或 API）
curl -X POST http://localhost:8080/api/projects/1/jira-config \
  -H "Authorization: Bearer TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "jiraServerUrl": "https://yourcompany.atlassian.net",
    "jiraProjectKey": "UAT",
    "username": "you@company.com",
    "apiToken": "your-token",
    "syncInterval": 5
  }'

# 2. 创建并流转一个 Issue 到 IN_DEV 触发推送
# 3. 检查 Jira 中是否创建对应 Issue
# 4. 检查 jira_mapping 表是否有映射记录
SELECT * FROM jira_mapping WHERE issue_id = <your_issue_id>;

# 5. 等待 5 分钟或手动触发轮询，验证状态回写
```

- [ ] **Step 4: 验证统计看板数据正确性**

```bash
# 查询项目统计
curl http://localhost:8080/api/stats/projects/1 \
  -H "Authorization: Bearer TOKEN"

# 预期返回包含：passRate, totalIssues, issueTrend(14条), moduleDistribution 等
```

- [ ] **Step 5: 提交最终版本**

```bash
cd uat-backend
git add .
git commit -m "feat: complete Phase 4 - Jira integration and statistics dashboard"

cd ../uat-frontend
git add .
git commit -m "feat: complete Phase 4 frontend - dashboard charts and Jira config"
```

---

## 验收标准

Phase 4 完成后，整个平台应满足：

**Jira 集成**
- [ ] 超管/项目经理可通过配置页填写 Jira Server URL、项目 Key、API Token
- [ ] 可启用/暂停单个项目的 Jira 同步
- [ ] 产品经理分配开发人员时，自动在 Jira 创建对应 Issue 并指派
- [ ] 开发人员提交修复（状态 → WAITING_VERIFY），Jira Issue 同步流转到 "In Review"
- [ ] 问题关闭（CLOSED），Jira Issue 同步标记为 "Done"
- [ ] `jira_mapping` 表记录平台 Issue ID 与 Jira Issue Key 的映射
- [ ] 定时轮询每 5 分钟从 Jira 拉取状态变更并回写平台
- [ ] Jira 调用失败不影响平台正常流转（异常仅记录日志）

**统计看板**
- [ ] 项目级看板展示：用例通过率仪表盘、缺陷趋势折线图（近14天）、优先级饼图、状态分布、模块条形图
- [ ] 管理层看板展示：所有项目通过率对比柱状图、项目质量汇总表（缺陷密度、修复时长、验证时长）
- [ ] 顶部指标卡实时反映：总缺陷数、待处理数、高优缺陷数、反馈处理率
- [ ] QA_MANAGER 和 SUPER_ADMIN 可访问管理层看板，其他角色不可见

**平台整体验收**
- [ ] Phase 1：用户登录、项目创建、成员管理、需求文档上传 ✅
- [ ] Phase 2：测试用例创建/导入/复用、测试计划、逐条执行、进度统计 ✅
- [ ] Phase 3：客户反馈、双链路流转、邮件通知、时间线 ✅
- [ ] Phase 4：Jira 双向同步、项目看板、管理层看板 ✅
