# UAT平台 Phase 2：测试核心 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现测试用例库（手工创建、Excel 导入、跨项目复用）和 UAT 执行（测试计划、逐条执行、实时进度），让测试人员能在平台内完成完整测试流程。

**Architecture:** 在 Phase 1 单体框架基础上新增 testcase 和 testplan 两个模块。测试用例支持版本历史追溯（独立版本表）。执行失败时可直接创建关联缺陷（仅创建 Issue 记录，缺陷完整流转在 Phase 3 实现）。Excel 导入在前端用 xlsx.js 解析后批量调用后端接口。

**Tech Stack:** Spring Boot 3 + MyBatis-Plus + MySQL（后端）/ Vue 3 + Element Plus + xlsx.js（前端）

**依赖:** Phase 1 完成（项目、用户、认证体系已就绪）

---

## 文件结构

### 后端新增

```
src/main/java/com/uat/module/
├── testcase/
│   ├── TestCaseController.java
│   ├── TestCaseService.java
│   ├── TestCaseMapper.java
│   ├── TestCaseVersionMapper.java
│   ├── entity/
│   │   ├── TestCase.java
│   │   └── TestCaseVersion.java
│   └── dto/
│       ├── CreateTestCaseRequest.java
│       ├── UpdateTestCaseRequest.java
│       ├── BatchImportRequest.java
│       └── TestCaseVO.java
└── testplan/
    ├── TestPlanController.java
    ├── TestPlanService.java
    ├── TestPlanMapper.java
    ├── TestExecutionMapper.java
    ├── entity/
    │   ├── TestPlan.java
    │   └── TestExecution.java
    └── dto/
        ├── CreateTestPlanRequest.java
        ├── UpdateExecutionRequest.java
        ├── TestPlanVO.java
        └── TestExecutionVO.java

src/main/resources/sql/
└── phase2.sql
```

### 前端新增

```
src/
├── api/
│   ├── testcase.js
│   └── testplan.js
└── views/
    ├── testcase/
    │   ├── TestCaseListView.vue          # 用例列表（含搜索/分类）
    │   ├── TestCaseFormView.vue          # 创建/编辑用例
    │   └── components/
    │       ├── ImportDialog.vue          # Excel 导入对话框
    │       └── CopyFromProjectDialog.vue # 跨项目复用对话框
    └── testplan/
        ├── TestPlanListView.vue          # 测试计划列表
        ├── TestPlanCreateView.vue        # 创建计划（选用例）
        └── TestExecutionView.vue         # 执行页（逐条执行）
```

---

## Task 1：数据库表设计

**Files:**
- Create: `src/main/resources/sql/phase2.sql`

- [ ] **Step 1: 创建测试用例表**

```sql
-- src/main/resources/sql/phase2.sql
USE uat_platform;

CREATE TABLE `test_case` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`       BIGINT       NOT NULL COMMENT '所属项目',
  `module_name`      VARCHAR(100) COMMENT '所属模块/功能域',
  `title`            VARCHAR(200) NOT NULL COMMENT '用例标题',
  `precondition`     TEXT         COMMENT '前置条件',
  `steps`            TEXT         NOT NULL COMMENT '测试步骤',
  `expected_result`  TEXT         NOT NULL COMMENT '预期结果',
  `priority`         VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM' COMMENT 'HIGH/MEDIUM/LOW',
  `status`           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/REVIEWING/PUBLISHED/DEPRECATED',
  `req_doc_ref`      VARCHAR(200) COMMENT '关联需求文档章节',
  `deleted`          TINYINT      NOT NULL DEFAULT 0,
  `created_by`       BIGINT       NOT NULL,
  `updated_by`       BIGINT,
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_module` (`project_id`, `module_name`)
) ENGINE=InnoDB COMMENT='测试用例';
```

- [ ] **Step 2: 创建用例版本历史表**

```sql
CREATE TABLE `test_case_version` (
  `id`              BIGINT   NOT NULL AUTO_INCREMENT,
  `test_case_id`    BIGINT   NOT NULL,
  `version_no`      INT      NOT NULL COMMENT '版本序号，从1开始递增',
  `title`           VARCHAR(200) NOT NULL,
  `precondition`    TEXT,
  `steps`           TEXT     NOT NULL,
  `expected_result` TEXT     NOT NULL,
  `priority`        VARCHAR(20),
  `status`          VARCHAR(20),
  `changed_by`      BIGINT   NOT NULL,
  `changed_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_test_case_id` (`test_case_id`)
) ENGINE=InnoDB COMMENT='测试用例版本历史';
```

- [ ] **Step 3: 创建测试计划表**

```sql
CREATE TABLE `test_plan` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`  BIGINT       NOT NULL,
  `name`        VARCHAR(200) NOT NULL COMMENT '计划名称',
  `description` TEXT,
  `assignee_id` BIGINT       COMMENT '负责执行人',
  `status`      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/COMPLETED',
  `start_date`  DATE,
  `end_date`    DATE,
  `deleted`     TINYINT      NOT NULL DEFAULT 0,
  `created_by`  BIGINT       NOT NULL,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB COMMENT='测试计划';
```

- [ ] **Step 4: 创建执行记录表**

```sql
CREATE TABLE `test_execution` (
  `id`             BIGINT   NOT NULL AUTO_INCREMENT,
  `test_plan_id`   BIGINT   NOT NULL,
  `test_case_id`   BIGINT   NOT NULL,
  `result`         VARCHAR(20) COMMENT 'PASS/FAIL/BLOCKED/SKIP/PENDING',
  `remark`         TEXT     COMMENT '执行备注',
  `attachment_path` VARCHAR(500) COMMENT '截图附件MinIO路径',
  `issue_id`       BIGINT   COMMENT '执行失败时关联的Issue ID',
  `executed_by`    BIGINT,
  `executed_at`    DATETIME,
  `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_plan_id` (`test_plan_id`),
  UNIQUE KEY `uk_plan_case` (`test_plan_id`, `test_case_id`)
) ENGINE=InnoDB COMMENT='测试执行记录';
```

- [ ] **Step 5: 提交**

```bash
git add src/main/resources/sql/phase2.sql
git commit -m "feat: add phase2 database schema for test cases, plans, executions"
```

---

## Task 2：测试用例实体与 Mapper

**Files:**
- Create: `src/main/java/com/uat/module/testcase/entity/TestCase.java`
- Create: `src/main/java/com/uat/module/testcase/entity/TestCaseVersion.java`
- Create: `src/main/java/com/uat/module/testcase/TestCaseMapper.java`
- Create: `src/main/java/com/uat/module/testcase/TestCaseVersionMapper.java`

- [ ] **Step 1: 创建 TestCase 实体**

```java
// src/main/java/com/uat/module/testcase/entity/TestCase.java
package com.uat.module.testcase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("test_case")
public class TestCase {
    @TableId(type = IdType.AUTO)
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
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 创建 TestCaseVersion 实体**

```java
// src/main/java/com/uat/module/testcase/entity/TestCaseVersion.java
package com.uat.module.testcase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("test_case_version")
public class TestCaseVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long testCaseId;
    private Integer versionNo;
    private String title;
    private String precondition;
    private String steps;
    private String expectedResult;
    private String priority;
    private String status;
    private Long changedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime changedAt;
}
```

- [ ] **Step 3: 创建 Mapper**

```java
// src/main/java/com/uat/module/testcase/TestCaseMapper.java
package com.uat.module.testcase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.testcase.entity.TestCase;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestCaseMapper extends BaseMapper<TestCase> {}
```

```java
// src/main/java/com/uat/module/testcase/TestCaseVersionMapper.java
package com.uat.module.testcase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.testcase.entity.TestCaseVersion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestCaseVersionMapper extends BaseMapper<TestCaseVersion> {}
```

- [ ] **Step 4: 提交**

```bash
git add src/main/java/com/uat/module/testcase/
git commit -m "feat: add TestCase and TestCaseVersion entities and mappers"
```

---

## Task 3：测试用例 DTO

**Files:**
- Create: `src/main/java/com/uat/module/testcase/dto/CreateTestCaseRequest.java`
- Create: `src/main/java/com/uat/module/testcase/dto/UpdateTestCaseRequest.java`
- Create: `src/main/java/com/uat/module/testcase/dto/BatchImportRequest.java`
- Create: `src/main/java/com/uat/module/testcase/dto/TestCaseVO.java`

- [ ] **Step 1: 创建 DTO**

```java
// src/main/java/com/uat/module/testcase/dto/CreateTestCaseRequest.java
package com.uat.module.testcase.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateTestCaseRequest {
    private String moduleName;
    @NotBlank private String title;
    private String precondition;
    @NotBlank private String steps;
    @NotBlank private String expectedResult;
    private String priority = "MEDIUM";
    private String reqDocRef;
}
```

```java
// src/main/java/com/uat/module/testcase/dto/UpdateTestCaseRequest.java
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
```

```java
// src/main/java/com/uat/module/testcase/dto/BatchImportRequest.java
package com.uat.module.testcase.dto;

import lombok.Data;
import java.util.List;

@Data
public class BatchImportRequest {
    private List<CreateTestCaseRequest> cases;
}
```

```java
// src/main/java/com/uat/module/testcase/dto/TestCaseVO.java
package com.uat.module.testcase.dto;

import lombok.Data;
import java.time.LocalDateTime;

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
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/testcase/dto/
git commit -m "feat: add TestCase DTOs"
```

---

## Task 4：测试用例 Service（含版本历史）

**Files:**
- Create: `src/main/java/com/uat/module/testcase/TestCaseService.java`
- Test: `src/test/java/com/uat/testcase/TestCaseServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/testcase/TestCaseServiceTest.java
package com.uat.testcase;

import com.uat.common.exception.BizException;
import com.uat.module.testcase.TestCaseService;
import com.uat.module.testcase.dto.CreateTestCaseRequest;
import com.uat.module.testcase.dto.UpdateTestCaseRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class TestCaseServiceTest {

    @Autowired TestCaseService testCaseService;

    @Test
    void create_and_find() {
        CreateTestCaseRequest req = new CreateTestCaseRequest();
        req.setTitle("用户登录-正常流程");
        req.setModuleName("认证模块");
        req.setSteps("1. 打开登录页\n2. 输入正确账号密码\n3. 点击登录");
        req.setExpectedResult("跳转到首页，显示用户名");
        req.setPriority("HIGH");

        var vo = testCaseService.create(1L, req, 1L);
        assertThat(vo.getId()).isNotNull();
        assertThat(vo.getStatus()).isEqualTo("DRAFT");
        assertThat(vo.getTitle()).isEqualTo("用户登录-正常流程");
    }

    @Test
    void update_creates_version_history() {
        CreateTestCaseRequest req = new CreateTestCaseRequest();
        req.setTitle("原始标题");
        req.setSteps("原始步骤");
        req.setExpectedResult("原始预期");
        var vo = testCaseService.create(1L, req, 1L);

        UpdateTestCaseRequest update = new UpdateTestCaseRequest();
        update.setTitle("修改后标题");
        update.setSteps("修改后步骤");
        testCaseService.update(vo.getId(), update, 1L);

        var versions = testCaseService.getVersionHistory(vo.getId());
        assertThat(versions).hasSize(1);
        assertThat(versions.get(0).getTitle()).isEqualTo("原始标题");
    }

    @Test
    void copyFromProject_duplicatesCase() {
        CreateTestCaseRequest req = new CreateTestCaseRequest();
        req.setTitle("可复用用例");
        req.setSteps("步骤");
        req.setExpectedResult("预期");
        var source = testCaseService.create(1L, req, 1L);

        // 复制到项目2
        var copied = testCaseService.copyToProject(source.getId(), 2L, 1L);
        assertThat(copied.getProjectId()).isEqualTo(2L);
        assertThat(copied.getTitle()).isEqualTo("可复用用例");
    }

    @Test
    void batchImport_createsMultipleCases() {
        var req1 = new CreateTestCaseRequest();
        req1.setTitle("批量用例1"); req1.setSteps("步骤1"); req1.setExpectedResult("预期1");
        var req2 = new CreateTestCaseRequest();
        req2.setTitle("批量用例2"); req2.setSteps("步骤2"); req2.setExpectedResult("预期2");

        var results = testCaseService.batchCreate(1L, java.util.List.of(req1, req2), 1L);
        assertThat(results).hasSize(2);
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=TestCaseServiceTest
```
预期：FAIL，`TestCaseService` 不存在

- [ ] **Step 3: 实现 TestCaseService**

```java
// src/main/java/com/uat/module/testcase/TestCaseService.java
package com.uat.module.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.module.testcase.dto.*;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testcase.entity.TestCaseVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TestCaseService {

    private final TestCaseMapper testCaseMapper;
    private final TestCaseVersionMapper versionMapper;

    @Transactional
    public TestCaseVO create(Long projectId, CreateTestCaseRequest req, Long userId) {
        TestCase tc = new TestCase();
        tc.setProjectId(projectId);
        tc.setModuleName(req.getModuleName());
        tc.setTitle(req.getTitle());
        tc.setPrecondition(req.getPrecondition());
        tc.setSteps(req.getSteps());
        tc.setExpectedResult(req.getExpectedResult());
        tc.setPriority(req.getPriority() != null ? req.getPriority() : "MEDIUM");
        tc.setStatus("DRAFT");
        tc.setReqDocRef(req.getReqDocRef());
        tc.setCreatedBy(userId);
        testCaseMapper.insert(tc);
        return toVO(tc);
    }

    @Transactional
    public List<TestCaseVO> batchCreate(Long projectId, List<CreateTestCaseRequest> requests, Long userId) {
        return requests.stream().map(req -> create(projectId, req, userId)).toList();
    }

    @Transactional
    public TestCaseVO update(Long id, UpdateTestCaseRequest req, Long userId) {
        TestCase tc = testCaseMapper.selectById(id);
        if (tc == null) throw new BizException("用例不存在");

        // 保存当前版本到历史
        saveVersion(tc);

        if (req.getTitle() != null) tc.setTitle(req.getTitle());
        if (req.getModuleName() != null) tc.setModuleName(req.getModuleName());
        if (req.getPrecondition() != null) tc.setPrecondition(req.getPrecondition());
        if (req.getSteps() != null) tc.setSteps(req.getSteps());
        if (req.getExpectedResult() != null) tc.setExpectedResult(req.getExpectedResult());
        if (req.getPriority() != null) tc.setPriority(req.getPriority());
        if (req.getStatus() != null) tc.setStatus(req.getStatus());
        if (req.getReqDocRef() != null) tc.setReqDocRef(req.getReqDocRef());
        tc.setUpdatedBy(userId);
        testCaseMapper.updateById(tc);
        return toVO(tc);
    }

    public PageResult<TestCaseVO> list(Long projectId, String moduleName, String status,
                                        String keyword, int page, int size) {
        LambdaQueryWrapper<TestCase> wrapper = new LambdaQueryWrapper<TestCase>()
                .eq(TestCase::getProjectId, projectId)
                .eq(moduleName != null, TestCase::getModuleName, moduleName)
                .eq(status != null, TestCase::getStatus, status)
                .like(keyword != null, TestCase::getTitle, keyword)
                .orderByDesc(TestCase::getCreatedAt);
        Page<TestCase> p = testCaseMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.convert(this::toVO));
    }

    public TestCaseVO getById(Long id) {
        TestCase tc = testCaseMapper.selectById(id);
        if (tc == null) throw new BizException("用例不存在");
        return toVO(tc);
    }

    public List<TestCaseVersion> getVersionHistory(Long testCaseId) {
        return versionMapper.selectList(
            new LambdaQueryWrapper<TestCaseVersion>()
                .eq(TestCaseVersion::getTestCaseId, testCaseId)
                .orderByDesc(TestCaseVersion::getVersionNo)
        );
    }

    @Transactional
    public TestCaseVO copyToProject(Long sourceId, Long targetProjectId, Long userId) {
        TestCase source = testCaseMapper.selectById(sourceId);
        if (source == null) throw new BizException("源用例不存在");
        CreateTestCaseRequest req = new CreateTestCaseRequest();
        req.setModuleName(source.getModuleName());
        req.setTitle(source.getTitle());
        req.setPrecondition(source.getPrecondition());
        req.setSteps(source.getSteps());
        req.setExpectedResult(source.getExpectedResult());
        req.setPriority(source.getPriority());
        req.setReqDocRef(source.getReqDocRef());
        return create(targetProjectId, req, userId);
    }

    @Transactional
    public void delete(Long id) {
        if (testCaseMapper.selectById(id) == null) throw new BizException("用例不存在");
        testCaseMapper.deleteById(id);
    }

    public List<String> listModules(Long projectId) {
        return testCaseMapper.selectList(
            new LambdaQueryWrapper<TestCase>()
                .eq(TestCase::getProjectId, projectId)
                .select(TestCase::getModuleName)
                .groupBy(TestCase::getModuleName)
                .isNotNull(TestCase::getModuleName)
        ).stream().map(TestCase::getModuleName).distinct().toList();
    }

    private void saveVersion(TestCase tc) {
        int maxVersion = versionMapper.selectCount(
            new LambdaQueryWrapper<TestCaseVersion>().eq(TestCaseVersion::getTestCaseId, tc.getId())
        ).intValue();
        TestCaseVersion v = new TestCaseVersion();
        v.setTestCaseId(tc.getId());
        v.setVersionNo(maxVersion + 1);
        v.setTitle(tc.getTitle());
        v.setPrecondition(tc.getPrecondition());
        v.setSteps(tc.getSteps());
        v.setExpectedResult(tc.getExpectedResult());
        v.setPriority(tc.getPriority());
        v.setStatus(tc.getStatus());
        v.setChangedBy(tc.getUpdatedBy() != null ? tc.getUpdatedBy() : tc.getCreatedBy());
        versionMapper.insert(v);
    }

    private TestCaseVO toVO(TestCase tc) {
        TestCaseVO vo = new TestCaseVO();
        vo.setId(tc.getId());
        vo.setProjectId(tc.getProjectId());
        vo.setModuleName(tc.getModuleName());
        vo.setTitle(tc.getTitle());
        vo.setPrecondition(tc.getPrecondition());
        vo.setSteps(tc.getSteps());
        vo.setExpectedResult(tc.getExpectedResult());
        vo.setPriority(tc.getPriority());
        vo.setStatus(tc.getStatus());
        vo.setReqDocRef(tc.getReqDocRef());
        vo.setCreatedBy(tc.getCreatedBy());
        vo.setCreatedAt(tc.getCreatedAt());
        vo.setUpdatedAt(tc.getUpdatedAt());
        return vo;
    }
}
```

- [ ] **Step 4: 运行测试，确认通过**

```bash
mvn test -Dtest=TestCaseServiceTest
```
预期：4 个测试均 PASS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/module/testcase/TestCaseService.java src/test/java/com/uat/testcase/
git commit -m "feat: add TestCaseService with version history and cross-project copy"
```

---

## Task 5：测试用例 Controller

**Files:**
- Create: `src/main/java/com/uat/module/testcase/TestCaseController.java`

- [ ] **Step 1: 创建 Controller**

```java
// src/main/java/com/uat/module/testcase/TestCaseController.java
package com.uat.module.testcase;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.testcase.dto.*;
import com.uat.module.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/test-cases")
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService testCaseService;

    @PostMapping
    public Result<TestCaseVO> create(@PathVariable Long projectId,
                                     @Valid @RequestBody CreateTestCaseRequest req,
                                     @AuthenticationPrincipal User user) {
        return Result.ok(testCaseService.create(projectId, req, user.getId()));
    }

    @PostMapping("/batch")
    public Result<List<TestCaseVO>> batchCreate(@PathVariable Long projectId,
                                                @RequestBody BatchImportRequest req,
                                                @AuthenticationPrincipal User user) {
        return Result.ok(testCaseService.batchCreate(projectId, req.getCases(), user.getId()));
    }

    @GetMapping
    public Result<PageResult<TestCaseVO>> list(
            @PathVariable Long projectId,
            @RequestParam(required = false) String moduleName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(testCaseService.list(projectId, moduleName, status, keyword, page, size));
    }

    @GetMapping("/{id}")
    public Result<TestCaseVO> getById(@PathVariable Long projectId, @PathVariable Long id) {
        return Result.ok(testCaseService.getById(id));
    }

    @PutMapping("/{id}")
    public Result<TestCaseVO> update(@PathVariable Long projectId,
                                     @PathVariable Long id,
                                     @RequestBody UpdateTestCaseRequest req,
                                     @AuthenticationPrincipal User user) {
        return Result.ok(testCaseService.update(id, req, user.getId()));
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long projectId, @PathVariable Long id) {
        testCaseService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/versions")
    public Result<?> versions(@PathVariable Long projectId, @PathVariable Long id) {
        return Result.ok(testCaseService.getVersionHistory(id));
    }

    @GetMapping("/modules")
    public Result<List<String>> modules(@PathVariable Long projectId) {
        return Result.ok(testCaseService.listModules(projectId));
    }

    @PostMapping("/{id}/copy-to/{targetProjectId}")
    public Result<TestCaseVO> copyTo(@PathVariable Long projectId,
                                     @PathVariable Long id,
                                     @PathVariable Long targetProjectId,
                                     @AuthenticationPrincipal User user) {
        return Result.ok(testCaseService.copyToProject(id, targetProjectId, user.getId()));
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/testcase/TestCaseController.java
git commit -m "feat: add TestCaseController with CRUD, batch import, copy endpoints"
```

---

## Task 6：测试计划实体、Mapper 与 DTO

**Files:**
- Create: `src/main/java/com/uat/module/testplan/entity/TestPlan.java`
- Create: `src/main/java/com/uat/module/testplan/entity/TestExecution.java`
- Create: `src/main/java/com/uat/module/testplan/TestPlanMapper.java`
- Create: `src/main/java/com/uat/module/testplan/TestExecutionMapper.java`
- Create: `src/main/java/com/uat/module/testplan/dto/CreateTestPlanRequest.java`
- Create: `src/main/java/com/uat/module/testplan/dto/UpdateExecutionRequest.java`
- Create: `src/main/java/com/uat/module/testplan/dto/TestPlanVO.java`
- Create: `src/main/java/com/uat/module/testplan/dto/TestExecutionVO.java`

- [ ] **Step 1: 创建实体**

```java
// src/main/java/com/uat/module/testplan/entity/TestPlan.java
package com.uat.module.testplan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("test_plan")
public class TestPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String name;
    private String description;
    private Long assigneeId;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long createdBy;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

```java
// src/main/java/com/uat/module/testplan/entity/TestExecution.java
package com.uat.module.testplan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("test_execution")
public class TestExecution {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long testPlanId;
    private Long testCaseId;
    private String result;
    private String remark;
    private String attachmentPath;
    private Long issueId;
    private Long executedBy;
    private LocalDateTime executedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 创建 Mapper**

```java
// src/main/java/com/uat/module/testplan/TestPlanMapper.java
package com.uat.module.testplan;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.testplan.entity.TestPlan;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestPlanMapper extends BaseMapper<TestPlan> {}
```

```java
// src/main/java/com/uat/module/testplan/TestExecutionMapper.java
package com.uat.module.testplan;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.testplan.entity.TestExecution;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TestExecutionMapper extends BaseMapper<TestExecution> {}
```

- [ ] **Step 3: 创建 DTO**

```java
// src/main/java/com/uat/module/testplan/dto/CreateTestPlanRequest.java
package com.uat.module.testplan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class CreateTestPlanRequest {
    @NotBlank private String name;
    private String description;
    private Long assigneeId;
    private LocalDate startDate;
    private LocalDate endDate;
    @NotEmpty(message = "请至少选择一个测试用例")
    private List<Long> testCaseIds;
}
```

```java
// src/main/java/com/uat/module/testplan/dto/UpdateExecutionRequest.java
package com.uat.module.testplan.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateExecutionRequest {
    @NotBlank private String result;  // PASS/FAIL/BLOCKED/SKIP
    private String remark;
    private String attachmentPath;
}
```

```java
// src/main/java/com/uat/module/testplan/dto/TestPlanVO.java
package com.uat.module.testplan.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class TestPlanVO {
    private Long id;
    private Long projectId;
    private String name;
    private String description;
    private Long assigneeId;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
    // 进度统计
    private int totalCount;
    private int executedCount;
    private int passCount;
    private int failCount;
}
```

```java
// src/main/java/com/uat/module/testplan/dto/TestExecutionVO.java
package com.uat.module.testplan.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class TestExecutionVO {
    private Long id;
    private Long testPlanId;
    private Long testCaseId;
    private String testCaseTitle;
    private String moduleName;
    private String priority;
    private String steps;
    private String expectedResult;
    private String result;
    private String remark;
    private String attachmentPath;
    private Long issueId;
    private Long executedBy;
    private LocalDateTime executedAt;
}
```

- [ ] **Step 4: 提交**

```bash
git add src/main/java/com/uat/module/testplan/
git commit -m "feat: add TestPlan and TestExecution entities, mappers, DTOs"
```

---

## Task 7：测试计划 Service

**Files:**
- Create: `src/main/java/com/uat/module/testplan/TestPlanService.java`
- Test: `src/test/java/com/uat/testplan/TestPlanServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/testplan/TestPlanServiceTest.java
package com.uat.testplan;

import com.uat.module.testcase.TestCaseService;
import com.uat.module.testcase.dto.CreateTestCaseRequest;
import com.uat.module.testplan.TestPlanService;
import com.uat.module.testplan.dto.CreateTestPlanRequest;
import com.uat.module.testplan.dto.UpdateExecutionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class TestPlanServiceTest {

    @Autowired TestPlanService testPlanService;
    @Autowired TestCaseService testCaseService;

    private Long createTestCase(String title) {
        CreateTestCaseRequest req = new CreateTestCaseRequest();
        req.setTitle(title);
        req.setSteps("步骤");
        req.setExpectedResult("预期");
        return testCaseService.create(1L, req, 1L).getId();
    }

    @Test
    void createPlan_generatesExecutions() {
        Long caseId1 = createTestCase("用例A");
        Long caseId2 = createTestCase("用例B");

        CreateTestPlanRequest req = new CreateTestPlanRequest();
        req.setName("Sprint 1 测试计划");
        req.setTestCaseIds(List.of(caseId1, caseId2));

        var plan = testPlanService.createPlan(1L, req, 1L);
        assertThat(plan.getId()).isNotNull();
        assertThat(plan.getStatus()).isEqualTo("PENDING");
        assertThat(plan.getTotalCount()).isEqualTo(2);
        assertThat(plan.getExecutedCount()).isEqualTo(0);
    }

    @Test
    void executeCase_updatesProgress() {
        Long caseId = createTestCase("执行测试用例");
        CreateTestPlanRequest req = new CreateTestPlanRequest();
        req.setName("执行测试计划");
        req.setTestCaseIds(List.of(caseId));
        var plan = testPlanService.createPlan(1L, req, 1L);

        var executions = testPlanService.getExecutions(plan.getId());
        Long execId = executions.get(0).getId();

        UpdateExecutionRequest updateReq = new UpdateExecutionRequest();
        updateReq.setResult("PASS");
        updateReq.setRemark("验证通过");
        testPlanService.updateExecution(execId, updateReq, 1L);

        var updated = testPlanService.getPlanById(plan.getId());
        assertThat(updated.getExecutedCount()).isEqualTo(1);
        assertThat(updated.getPassCount()).isEqualTo(1);
    }

    @Test
    void allCasesExecuted_planStatusCompleted() {
        Long caseId = createTestCase("完成测试用例");
        CreateTestPlanRequest req = new CreateTestPlanRequest();
        req.setName("完成计划");
        req.setTestCaseIds(List.of(caseId));
        var plan = testPlanService.createPlan(1L, req, 1L);

        var executions = testPlanService.getExecutions(plan.getId());
        UpdateExecutionRequest updateReq = new UpdateExecutionRequest();
        updateReq.setResult("PASS");
        testPlanService.updateExecution(executions.get(0).getId(), updateReq, 1L);

        var updated = testPlanService.getPlanById(plan.getId());
        assertThat(updated.getStatus()).isEqualTo("COMPLETED");
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=TestPlanServiceTest
```
预期：FAIL，`TestPlanService` 不存在

- [ ] **Step 3: 实现 TestPlanService**

```java
// src/main/java/com/uat/module/testplan/TestPlanService.java
package com.uat.module.testplan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.module.testcase.TestCaseMapper;
import com.uat.module.testcase.entity.TestCase;
import com.uat.module.testplan.dto.*;
import com.uat.module.testplan.entity.TestExecution;
import com.uat.module.testplan.entity.TestPlan;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TestPlanService {

    private final TestPlanMapper planMapper;
    private final TestExecutionMapper executionMapper;
    private final TestCaseMapper testCaseMapper;

    @Transactional
    public TestPlanVO createPlan(Long projectId, CreateTestPlanRequest req, Long userId) {
        TestPlan plan = new TestPlan();
        plan.setProjectId(projectId);
        plan.setName(req.getName());
        plan.setDescription(req.getDescription());
        plan.setAssigneeId(req.getAssigneeId());
        plan.setStatus("PENDING");
        plan.setStartDate(req.getStartDate());
        plan.setEndDate(req.getEndDate());
        plan.setCreatedBy(userId);
        planMapper.insert(plan);

        // 为每个选中的用例创建执行记录（初始状态 PENDING）
        for (Long caseId : req.getTestCaseIds()) {
            TestExecution exec = new TestExecution();
            exec.setTestPlanId(plan.getId());
            exec.setTestCaseId(caseId);
            exec.setResult("PENDING");
            executionMapper.insert(exec);
        }

        return getPlanById(plan.getId());
    }

    public PageResult<TestPlanVO> listPlans(Long projectId, int page, int size) {
        Page<TestPlan> p = planMapper.selectPage(
            new Page<>(page, size),
            new LambdaQueryWrapper<TestPlan>()
                .eq(TestPlan::getProjectId, projectId)
                .orderByDesc(TestPlan::getCreatedAt)
        );
        return PageResult.of(p.convert(plan -> buildVO(plan)));
    }

    public TestPlanVO getPlanById(Long planId) {
        TestPlan plan = planMapper.selectById(planId);
        if (plan == null) throw new BizException("测试计划不存在");
        return buildVO(plan);
    }

    public List<TestExecutionVO> getExecutions(Long planId) {
        List<TestExecution> executions = executionMapper.selectList(
            new LambdaQueryWrapper<TestExecution>().eq(TestExecution::getTestPlanId, planId)
        );
        List<Long> caseIds = executions.stream().map(TestExecution::getTestCaseId).toList();
        Map<Long, TestCase> caseMap = caseIds.isEmpty() ? Map.of() :
            testCaseMapper.selectBatchIds(caseIds).stream()
                .collect(Collectors.toMap(TestCase::getId, c -> c));

        return executions.stream().map(exec -> {
            TestExecutionVO vo = new TestExecutionVO();
            vo.setId(exec.getId());
            vo.setTestPlanId(exec.getTestPlanId());
            vo.setTestCaseId(exec.getTestCaseId());
            vo.setResult(exec.getResult());
            vo.setRemark(exec.getRemark());
            vo.setAttachmentPath(exec.getAttachmentPath());
            vo.setIssueId(exec.getIssueId());
            vo.setExecutedBy(exec.getExecutedBy());
            vo.setExecutedAt(exec.getExecutedAt());
            TestCase tc = caseMap.get(exec.getTestCaseId());
            if (tc != null) {
                vo.setTestCaseTitle(tc.getTitle());
                vo.setModuleName(tc.getModuleName());
                vo.setPriority(tc.getPriority());
                vo.setSteps(tc.getSteps());
                vo.setExpectedResult(tc.getExpectedResult());
            }
            return vo;
        }).toList();
    }

    @Transactional
    public TestExecutionVO updateExecution(Long execId, UpdateExecutionRequest req, Long userId) {
        TestExecution exec = executionMapper.selectById(execId);
        if (exec == null) throw new BizException("执行记录不存在");

        exec.setResult(req.getResult());
        exec.setRemark(req.getRemark());
        if (req.getAttachmentPath() != null) exec.setAttachmentPath(req.getAttachmentPath());
        exec.setExecutedBy(userId);
        exec.setExecutedAt(LocalDateTime.now());
        executionMapper.updateById(exec);

        // 检查计划是否全部执行完毕，若是则自动标记为 COMPLETED
        checkAndCompletePlan(exec.getTestPlanId());

        return getExecutions(exec.getTestPlanId()).stream()
            .filter(v -> v.getId().equals(execId)).findFirst()
            .orElseThrow(() -> new BizException("执行记录不存在"));
    }

    private void checkAndCompletePlan(Long planId) {
        long totalCount = executionMapper.selectCount(
            new LambdaQueryWrapper<TestExecution>().eq(TestExecution::getTestPlanId, planId)
        );
        long pendingCount = executionMapper.selectCount(
            new LambdaQueryWrapper<TestExecution>()
                .eq(TestExecution::getTestPlanId, planId)
                .eq(TestExecution::getResult, "PENDING")
        );
        if (pendingCount == 0 && totalCount > 0) {
            TestPlan plan = planMapper.selectById(planId);
            plan.setStatus("COMPLETED");
            planMapper.updateById(plan);
        }
    }

    private TestPlanVO buildVO(TestPlan plan) {
        TestPlanVO vo = new TestPlanVO();
        vo.setId(plan.getId());
        vo.setProjectId(plan.getProjectId());
        vo.setName(plan.getName());
        vo.setDescription(plan.getDescription());
        vo.setAssigneeId(plan.getAssigneeId());
        vo.setStatus(plan.getStatus());
        vo.setStartDate(plan.getStartDate());
        vo.setEndDate(plan.getEndDate());
        vo.setCreatedAt(plan.getCreatedAt());

        List<TestExecution> executions = executionMapper.selectList(
            new LambdaQueryWrapper<TestExecution>().eq(TestExecution::getTestPlanId, plan.getId())
        );
        vo.setTotalCount(executions.size());
        vo.setExecutedCount((int) executions.stream().filter(e -> !"PENDING".equals(e.getResult())).count());
        vo.setPassCount((int) executions.stream().filter(e -> "PASS".equals(e.getResult())).count());
        vo.setFailCount((int) executions.stream().filter(e -> "FAIL".equals(e.getResult())).count());
        return vo;
    }
}
```

- [ ] **Step 4: 运行测试，确认通过**

```bash
mvn test -Dtest=TestPlanServiceTest
```
预期：3 个测试均 PASS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/module/testplan/TestPlanService.java src/test/java/com/uat/testplan/
git commit -m "feat: add TestPlanService with execution tracking and auto-complete"
```

---

## Task 8：测试计划 Controller

**Files:**
- Create: `src/main/java/com/uat/module/testplan/TestPlanController.java`

- [ ] **Step 1: 创建 Controller**

```java
// src/main/java/com/uat/module/testplan/TestPlanController.java
package com.uat.module.testplan;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.testplan.dto.*;
import com.uat.module.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/test-plans")
@RequiredArgsConstructor
public class TestPlanController {

    private final TestPlanService testPlanService;

    @PostMapping
    public Result<TestPlanVO> create(@PathVariable Long projectId,
                                     @Valid @RequestBody CreateTestPlanRequest req,
                                     @AuthenticationPrincipal User user) {
        return Result.ok(testPlanService.createPlan(projectId, req, user.getId()));
    }

    @GetMapping
    public Result<PageResult<TestPlanVO>> list(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(testPlanService.listPlans(projectId, page, size));
    }

    @GetMapping("/{planId}")
    public Result<TestPlanVO> getById(@PathVariable Long projectId, @PathVariable Long planId) {
        return Result.ok(testPlanService.getPlanById(planId));
    }

    @GetMapping("/{planId}/executions")
    public Result<List<TestExecutionVO>> executions(@PathVariable Long projectId,
                                                     @PathVariable Long planId) {
        return Result.ok(testPlanService.getExecutions(planId));
    }

    @PutMapping("/{planId}/executions/{execId}")
    public Result<TestExecutionVO> updateExecution(@PathVariable Long projectId,
                                                    @PathVariable Long planId,
                                                    @PathVariable Long execId,
                                                    @Valid @RequestBody UpdateExecutionRequest req,
                                                    @AuthenticationPrincipal User user) {
        return Result.ok(testPlanService.updateExecution(execId, req, user.getId()));
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/uat/module/testplan/TestPlanController.java
git commit -m "feat: add TestPlanController"
```

---

## Task 9：前端测试用例列表页

**Files:**
- Create: `src/api/testcase.js`
- Create: `src/views/testcase/TestCaseListView.vue`
- Modify: `src/router/index.js`
- Modify: `src/views/layout/LayoutView.vue`

- [ ] **Step 1: 创建测试用例 API**

```js
// src/api/testcase.js
import request from './request'

export const listTestCases = (projectId, params) =>
  request.get(`/projects/${projectId}/test-cases`, { params })

export const getTestCase = (projectId, id) =>
  request.get(`/projects/${projectId}/test-cases/${id}`)

export const createTestCase = (projectId, data) =>
  request.post(`/projects/${projectId}/test-cases`, data)

export const updateTestCase = (projectId, id, data) =>
  request.put(`/projects/${projectId}/test-cases/${id}`, data)

export const deleteTestCase = (projectId, id) =>
  request.delete(`/projects/${projectId}/test-cases/${id}`)

export const batchImportTestCases = (projectId, data) =>
  request.post(`/projects/${projectId}/test-cases/batch`, data)

export const getModules = (projectId) =>
  request.get(`/projects/${projectId}/test-cases/modules`)

export const getVersionHistory = (projectId, id) =>
  request.get(`/projects/${projectId}/test-cases/${id}/versions`)

export const copyTestCase = (projectId, id, targetProjectId) =>
  request.post(`/projects/${projectId}/test-cases/${id}/copy-to/${targetProjectId}`)
```

- [ ] **Step 2: 创建测试用例列表页**

```vue
<!-- src/views/testcase/TestCaseListView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
      <div style="display:flex;gap:8px">
        <el-select v-model="filters.moduleName" placeholder="所有模块" clearable style="width:160px" @change="load">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-select v-model="filters.status" placeholder="所有状态" clearable style="width:140px" @change="load">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="待评审" value="REVIEWING" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已废弃" value="DEPRECATED" />
        </el-select>
        <el-input v-model="filters.keyword" placeholder="搜索用例标题" clearable style="width:200px"
                  @keyup.enter="load" @clear="load">
          <template #suffix><el-icon @click="load"><Search /></el-icon></template>
        </el-input>
      </div>
      <div style="display:flex;gap:8px">
        <el-button @click="showImport = true">Excel 导入</el-button>
        <el-button @click="showCopy = true">从其他项目复用</el-button>
        <el-button type="primary" @click="$router.push(`/projects/${projectId}/test-cases/create`)">
          新建用例
        </el-button>
      </div>
    </div>

    <el-table :data="cases" border v-loading="loading">
      <el-table-column prop="moduleName" label="模块" width="120" />
      <el-table-column prop="title" label="用例标题" min-width="200">
        <template #default="{ row }">
          <el-link type="primary" @click="$router.push(`/projects/${projectId}/test-cases/${row.id}`)">
            {{ row.title }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="priority" label="优先级" width="90">
        <template #default="{ row }">
          <el-tag :type="priorityType(row.priority)" size="small">{{ priorityLabel(row.priority) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reqDocRef" label="关联需求" width="130" />
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <el-button text type="primary" size="small"
                     @click="$router.push(`/projects/${projectId}/test-cases/${row.id}/edit`)">编辑</el-button>
          <el-button text type="danger" size="small" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top:16px" :total="total" v-model:current-page="page"
                   :page-size="20" @current-change="load" layout="total, prev, pager, next" />

    <!-- Excel 导入对话框 -->
    <ImportDialog v-model="showImport" :project-id="projectId" @imported="load" />
    <!-- 跨项目复用对话框 -->
    <CopyFromProjectDialog v-model="showCopy" :project-id="projectId" @copied="load" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { listTestCases, deleteTestCase, getModules } from '@/api/testcase'
import ImportDialog from './components/ImportDialog.vue'
import CopyFromProjectDialog from './components/CopyFromProjectDialog.vue'

const route = useRoute()
const projectId = route.params.id

const cases = ref([])
const modules = ref([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)
const showImport = ref(false)
const showCopy = ref(false)

const filters = reactive({ moduleName: '', status: '', keyword: '' })

const priorityLabel = (p) => ({ HIGH: '高', MEDIUM: '中', LOW: '低' }[p] || p)
const priorityType = (p) => ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'info' }[p] || '')
const statusLabel = (s) => ({ DRAFT: '草稿', REVIEWING: '待评审', PUBLISHED: '已发布', DEPRECATED: '已废弃' }[s] || s)
const statusType = (s) => ({ DRAFT: 'info', REVIEWING: 'warning', PUBLISHED: 'success', DEPRECATED: '' }[s] || '')

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: 20 }
    if (filters.moduleName) params.moduleName = filters.moduleName
    if (filters.status) params.status = filters.status
    if (filters.keyword) params.keyword = filters.keyword
    const res = await listTestCases(projectId, params)
    cases.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除用例「${row.title}」吗？`)
  await deleteTestCase(projectId, row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  const res = await getModules(projectId)
  modules.value = res.data
  load()
})
</script>
```

- [ ] **Step 3: 在路由中添加测试用例相关路由**

在 `src/router/index.js` 的 children 数组中添加：

```js
{ path: 'projects/:id/test-cases', component: () => import('@/views/testcase/TestCaseListView.vue') },
{ path: 'projects/:id/test-cases/create', component: () => import('@/views/testcase/TestCaseFormView.vue') },
{ path: 'projects/:id/test-cases/:caseId/edit', component: () => import('@/views/testcase/TestCaseFormView.vue') },
{ path: 'projects/:id/test-plans', component: () => import('@/views/testplan/TestPlanListView.vue') },
{ path: 'projects/:id/test-plans/create', component: () => import('@/views/testplan/TestPlanCreateView.vue') },
{ path: 'projects/:id/test-plans/:planId/execute', component: () => import('@/views/testplan/TestExecutionView.vue') },
```

- [ ] **Step 4: 在侧边栏添加导航（LayoutView.vue）**

在 `src/views/layout/LayoutView.vue` 的 `el-menu` 中，在项目管理下方添加（当进入项目详情时展示子菜单）：

```vue
<el-menu-item :index="`/projects/${currentProjectId}/test-cases`">测试用例库</el-menu-item>
<el-menu-item :index="`/projects/${currentProjectId}/test-plans`">测试计划</el-menu-item>
```

并在 `script setup` 中添加：

```js
import { useRoute } from 'vue-router'
const route = useRoute()
const currentProjectId = computed(() => route.params.id)
```

加上 `import { computed } from 'vue'`。

- [ ] **Step 5: 提交**

```bash
git add src/api/testcase.js src/views/testcase/TestCaseListView.vue src/router/index.js src/views/layout/LayoutView.vue
git commit -m "feat: add test case list view with filters and navigation"
```

---

## Task 10：Excel 导入与跨项目复用对话框

**Files:**
- Create: `src/views/testcase/components/ImportDialog.vue`
- Create: `src/views/testcase/components/CopyFromProjectDialog.vue`

- [ ] **Step 1: 创建 Excel 导入对话框**

前端用 xlsx.js 解析 Excel，解析后批量调用后端接口。Excel 列顺序：模块名 | 用例标题 | 前置条件 | 测试步骤 | 预期结果 | 优先级 | 关联需求。

```vue
<!-- src/views/testcase/components/ImportDialog.vue -->
<template>
  <el-dialog v-model="visible" title="Excel 批量导入用例" width="560px" @close="reset">
    <div>
      <el-alert type="info" :closable="false" style="margin-bottom:16px">
        <template #title>
          Excel 列顺序：模块名 | 用例标题 | 前置条件 | 测试步骤 | 预期结果 | 优先级(HIGH/MEDIUM/LOW) | 关联需求章节
        </template>
      </el-alert>

      <el-upload drag accept=".xlsx,.xls" :auto-upload="false" :on-change="handleFileChange"
                 :show-file-list="false">
        <el-icon style="font-size:48px;color:#c0c4cc"><UploadFilled /></el-icon>
        <div style="margin-top:8px">拖拽或点击上传 Excel 文件</div>
      </el-upload>

      <div v-if="preview.length" style="margin-top:16px">
        <div style="margin-bottom:8px;color:#666">预览（共 {{ preview.length }} 条）</div>
        <el-table :data="preview.slice(0, 5)" border size="small" max-height="200">
          <el-table-column prop="moduleName" label="模块" width="100" />
          <el-table-column prop="title" label="标题" min-width="150" />
          <el-table-column prop="priority" label="优先级" width="80" />
        </el-table>
        <div v-if="preview.length > 5" style="color:#999;font-size:12px;margin-top:4px">
          仅展示前5条，实际将导入全部 {{ preview.length }} 条
        </div>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="importing" :disabled="!preview.length" @click="handleImport">
        导入 {{ preview.length }} 条
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import { batchImportTestCases } from '@/api/testcase'

const props = defineProps({ modelValue: Boolean, projectId: [String, Number] })
const emit = defineEmits(['update:modelValue', 'imported'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const preview = ref([])
const importing = ref(false)

function handleFileChange(file) {
  const reader = new FileReader()
  reader.onload = (e) => {
    const wb = XLSX.read(e.target.result, { type: 'binary' })
    const sheet = wb.Sheets[wb.SheetNames[0]]
    const rows = XLSX.utils.sheet_to_json(sheet, { header: 1 })
    // 跳过第一行（表头）
    preview.value = rows.slice(1)
      .filter(row => row[1])  // 用例标题不能为空
      .map(row => ({
        moduleName: row[0] || '',
        title: String(row[1]),
        precondition: row[2] || '',
        steps: String(row[3] || ''),
        expectedResult: String(row[4] || ''),
        priority: ['HIGH', 'MEDIUM', 'LOW'].includes(String(row[5]).toUpperCase())
          ? String(row[5]).toUpperCase() : 'MEDIUM',
        reqDocRef: row[6] || ''
      }))
  }
  reader.readAsBinaryString(file.raw)
}

async function handleImport() {
  importing.value = true
  try {
    await batchImportTestCases(props.projectId, { cases: preview.value })
    ElMessage.success(`成功导入 ${preview.value.length} 条用例`)
    emit('imported')
    visible.value = false
  } finally {
    importing.value = false
  }
}

function reset() { preview.value = [] }
</script>
```

- [ ] **Step 2: 创建跨项目复用对话框**

```vue
<!-- src/views/testcase/components/CopyFromProjectDialog.vue -->
<template>
  <el-dialog v-model="visible" title="从其他项目复用用例" width="720px">
    <div style="display:flex;gap:16px">
      <!-- 左：选择项目 -->
      <div style="width:200px;flex-shrink:0">
        <div style="font-weight:bold;margin-bottom:8px">选择来源项目</div>
        <el-menu @select="selectProject">
          <el-menu-item v-for="p in otherProjects" :key="p.id" :index="String(p.id)">
            {{ p.name }}
          </el-menu-item>
        </el-menu>
      </div>
      <!-- 右：选择用例 -->
      <div style="flex:1">
        <div style="font-weight:bold;margin-bottom:8px">
          选择用例（已选 {{ selectedIds.length }} 个）
        </div>
        <el-table :data="sourceCases" border v-loading="loadingCases" size="small"
                  @selection-change="selectedIds = $event.map(r => r.id)">
          <el-table-column type="selection" width="46" />
          <el-table-column prop="moduleName" label="模块" width="100" />
          <el-table-column prop="title" label="用例标题" />
          <el-table-column prop="priority" label="优先级" width="80" />
        </el-table>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="copying" :disabled="!selectedIds.length" @click="handleCopy">
        复制到当前项目（{{ selectedIds.length }} 个）
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listProjects } from '@/api/project'
import { listTestCases, copyTestCase } from '@/api/testcase'

const props = defineProps({ modelValue: Boolean, projectId: [String, Number] })
const emit = defineEmits(['update:modelValue', 'copied'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const otherProjects = ref([])
const sourceCases = ref([])
const selectedIds = ref([])
const loadingCases = ref(false)
const copying = ref(false)

onMounted(async () => {
  const res = await listProjects({ page: 1, size: 100 })
  otherProjects.value = res.data.records.filter(p => String(p.id) !== String(props.projectId))
})

async function selectProject(projectId) {
  loadingCases.value = true
  selectedIds.value = []
  try {
    const res = await listTestCases(projectId, { page: 1, size: 200, status: 'PUBLISHED' })
    sourceCases.value = res.data.records
  } finally {
    loadingCases.value = false
  }
}

async function handleCopy() {
  copying.value = true
  const sourceProjectId = otherProjects.value.find(p =>
    sourceCases.value.some(c => c.id === selectedIds.value[0])
  )?.id
  try {
    for (const id of selectedIds.value) {
      await copyTestCase(sourceProjectId, id, props.projectId)
    }
    ElMessage.success(`成功复制 ${selectedIds.value.length} 个用例`)
    emit('copied')
    visible.value = false
  } finally {
    copying.value = false
  }
}
</script>
```

- [ ] **Step 3: 提交**

```bash
git add src/views/testcase/components/
git commit -m "feat: add Excel import dialog and cross-project copy dialog"
```

---

## Task 11：测试用例创建/编辑表单页

**Files:**
- Create: `src/views/testcase/TestCaseFormView.vue`

- [ ] **Step 1: 创建表单页**

```vue
<!-- src/views/testcase/TestCaseFormView.vue -->
<template>
  <el-card style="max-width:800px;margin:0 auto">
    <template #header>{{ isEdit ? '编辑测试用例' : '新建测试用例' }}</template>
    <el-form :model="form" :rules="rules" ref="formRef" label-width="110px">
      <el-form-item label="所属模块">
        <el-autocomplete v-model="form.moduleName" :fetch-suggestions="suggestModules"
                         placeholder="输入或选择模块" style="width:100%" />
      </el-form-item>
      <el-form-item label="用例标题" prop="title">
        <el-input v-model="form.title" />
      </el-form-item>
      <el-form-item label="优先级">
        <el-radio-group v-model="form.priority">
          <el-radio value="HIGH">高</el-radio>
          <el-radio value="MEDIUM">中</el-radio>
          <el-radio value="LOW">低</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="关联需求章节">
        <el-input v-model="form.reqDocRef" placeholder="如：第3章 3.2.1节" />
      </el-form-item>
      <el-form-item label="前置条件">
        <el-input v-model="form.precondition" type="textarea" :rows="2" placeholder="用例执行前需要满足的条件" />
      </el-form-item>
      <el-form-item label="测试步骤" prop="steps">
        <el-input v-model="form.steps" type="textarea" :rows="5"
                  placeholder="1. 第一步&#10;2. 第二步&#10;3. 第三步" />
      </el-form-item>
      <el-form-item label="预期结果" prop="expectedResult">
        <el-input v-model="form.expectedResult" type="textarea" :rows="3" placeholder="执行后预期看到的结果" />
      </el-form-item>
      <el-form-item v-if="isEdit" label="状态">
        <el-select v-model="form.status">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="待评审" value="REVIEWING" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已废弃" value="DEPRECATED" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSubmit">
          {{ isEdit ? '保存修改' : '创建用例' }}
        </el-button>
        <el-button @click="$router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTestCase, updateTestCase, getTestCase, getModules } from '@/api/testcase'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id
const caseId = route.params.caseId
const isEdit = computed(() => !!caseId)

const formRef = ref()
const loading = ref(false)
const modules = ref([])

const form = reactive({
  moduleName: '', title: '', precondition: '', steps: '',
  expectedResult: '', priority: 'MEDIUM', reqDocRef: '', status: 'DRAFT'
})

const rules = {
  title: [{ required: true, message: '请输入用例标题' }],
  steps: [{ required: true, message: '请输入测试步骤' }],
  expectedResult: [{ required: true, message: '请输入预期结果' }]
}

function suggestModules(query, cb) {
  cb(modules.value.filter(m => m.toLowerCase().includes(query.toLowerCase()))
    .map(m => ({ value: m })))
}

async function handleSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    if (isEdit.value) {
      await updateTestCase(projectId, caseId, form)
      ElMessage.success('保存成功')
    } else {
      await createTestCase(projectId, form)
      ElMessage.success('用例创建成功')
    }
    router.push(`/projects/${projectId}/test-cases`)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const res = await getModules(projectId)
  modules.value = res.data
  if (isEdit.value) {
    const tc = await getTestCase(projectId, caseId)
    Object.assign(form, tc.data)
  }
})
</script>
```

- [ ] **Step 2: 提交**

```bash
git add src/views/testcase/TestCaseFormView.vue
git commit -m "feat: add test case create/edit form view"
```

---

## Task 12：测试计划列表与创建页

**Files:**
- Create: `src/api/testplan.js`
- Create: `src/views/testplan/TestPlanListView.vue`
- Create: `src/views/testplan/TestPlanCreateView.vue`

- [ ] **Step 1: 创建测试计划 API**

```js
// src/api/testplan.js
import request from './request'

export const listTestPlans = (projectId, params) =>
  request.get(`/projects/${projectId}/test-plans`, { params })

export const createTestPlan = (projectId, data) =>
  request.post(`/projects/${projectId}/test-plans`, data)

export const getTestPlan = (projectId, planId) =>
  request.get(`/projects/${projectId}/test-plans/${planId}`)

export const getExecutions = (projectId, planId) =>
  request.get(`/projects/${projectId}/test-plans/${planId}/executions`)

export const updateExecution = (projectId, planId, execId, data) =>
  request.put(`/projects/${projectId}/test-plans/${planId}/executions/${execId}`, data)
```

- [ ] **Step 2: 创建测试计划列表页**

```vue
<!-- src/views/testplan/TestPlanListView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>测试计划</h3>
      <el-button type="primary" @click="$router.push(`/projects/${projectId}/test-plans/create`)">
        新建计划
      </el-button>
    </div>

    <el-row :gutter="16">
      <el-col :span="8" v-for="plan in plans" :key="plan.id" style="margin-bottom:16px">
        <el-card shadow="hover">
          <div style="display:flex;justify-content:space-between;align-items:flex-start">
            <span style="font-weight:bold;font-size:15px">{{ plan.name }}</span>
            <el-tag :type="planStatusType(plan.status)" size="small">{{ planStatusLabel(plan.status) }}</el-tag>
          </div>
          <div style="margin:12px 0">
            <el-progress :percentage="progressPercent(plan)"
                         :status="plan.status === 'COMPLETED' ? 'success' : ''" />
            <div style="font-size:12px;color:#666;margin-top:4px">
              已执行 {{ plan.executedCount }} / {{ plan.totalCount }} 条 &nbsp;
              通过 <span style="color:#67c23a">{{ plan.passCount }}</span> &nbsp;
              失败 <span style="color:#f56c6c">{{ plan.failCount }}</span>
            </div>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span style="font-size:12px;color:#999">{{ plan.startDate }} ~ {{ plan.endDate }}</span>
            <el-button type="primary" size="small"
                       @click="$router.push(`/projects/${projectId}/test-plans/${plan.id}/execute`)">
              {{ plan.status === 'COMPLETED' ? '查看结果' : '开始执行' }}
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { listTestPlans } from '@/api/testplan'

const route = useRoute()
const projectId = route.params.id
const plans = ref([])

const planStatusLabel = (s) => ({ PENDING: '待开始', RUNNING: '执行中', COMPLETED: '已完成' }[s] || s)
const planStatusType = (s) => ({ PENDING: 'info', RUNNING: 'warning', COMPLETED: 'success' }[s] || '')
const progressPercent = (plan) => plan.totalCount === 0 ? 0 :
  Math.round((plan.executedCount / plan.totalCount) * 100)

onMounted(async () => {
  const res = await listTestPlans(projectId, { page: 1, size: 100 })
  plans.value = res.data.records
})
</script>
```

- [ ] **Step 3: 创建测试计划创建页**

```vue
<!-- src/views/testplan/TestPlanCreateView.vue -->
<template>
  <el-card style="max-width:900px;margin:0 auto">
    <template #header>新建测试计划</template>
    <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="计划名称" prop="name">
        <el-input v-model="form.name" />
      </el-form-item>
      <el-form-item label="执行人">
        <el-select v-model="form.assigneeId" placeholder="选择执行人" style="width:200px">
          <el-option v-for="m in members" :key="m.userId" :label="m.realName" :value="m.userId" />
        </el-select>
      </el-form-item>
      <el-form-item label="执行周期">
        <el-date-picker v-model="dateRange" type="daterange"
                        start-placeholder="开始" end-placeholder="结束"
                        format="YYYY-MM-DD" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="选择用例" prop="testCaseIds">
        <div style="width:100%">
          <div style="margin-bottom:8px;display:flex;gap:8px">
            <el-select v-model="moduleFilter" placeholder="按模块筛选" clearable style="width:160px"
                       @change="filterCases">
              <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
            </el-select>
            <span style="line-height:32px;color:#666">已选 {{ form.testCaseIds.length }} 个用例</span>
          </div>
          <el-table :data="filteredCases" border size="small" max-height="360"
                    @selection-change="form.testCaseIds = $event.map(r => r.id)">
            <el-table-column type="selection" width="46" />
            <el-table-column prop="moduleName" label="模块" width="110" />
            <el-table-column prop="title" label="用例标题" />
            <el-table-column prop="priority" label="优先级" width="80">
              <template #default="{ row }">
                <el-tag :type="{ HIGH:'danger', MEDIUM:'warning', LOW:'info' }[row.priority]" size="small">
                  {{ { HIGH:'高', MEDIUM:'中', LOW:'低' }[row.priority] }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSubmit">创建计划</el-button>
        <el-button @click="$router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTestPlan } from '@/api/testplan'
import { listTestCases, getModules } from '@/api/testcase'
import { listMembers } from '@/api/project'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id

const formRef = ref()
const loading = ref(false)
const allCases = ref([])
const filteredCases = ref([])
const modules = ref([])
const members = ref([])
const dateRange = ref([])
const moduleFilter = ref('')

const form = reactive({ name: '', assigneeId: null, startDate: '', endDate: '', testCaseIds: [] })
const rules = {
  name: [{ required: true, message: '请输入计划名称' }],
  testCaseIds: [{ type: 'array', min: 1, message: '请至少选择一个用例' }]
}

watch(dateRange, (val) => { form.startDate = val?.[0] || ''; form.endDate = val?.[1] || '' })

function filterCases() {
  filteredCases.value = moduleFilter.value
    ? allCases.value.filter(c => c.moduleName === moduleFilter.value)
    : allCases.value
}

async function handleSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const plan = await createTestPlan(projectId, form)
    ElMessage.success('测试计划创建成功')
    router.push(`/projects/${projectId}/test-plans/${plan.data.id}/execute`)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const [casesRes, modulesRes, membersRes] = await Promise.all([
    listTestCases(projectId, { page: 1, size: 500, status: 'PUBLISHED' }),
    getModules(projectId),
    listMembers(projectId)
  ])
  allCases.value = casesRes.data.records
  filteredCases.value = casesRes.data.records
  modules.value = modulesRes.data
  members.value = membersRes.data
})
</script>
```

- [ ] **Step 4: 提交**

```bash
git add src/api/testplan.js src/views/testplan/TestPlanListView.vue src/views/testplan/TestPlanCreateView.vue
git commit -m "feat: add test plan list and create views"
```

---

## Task 13：UAT 执行页

**Files:**
- Create: `src/views/testplan/TestExecutionView.vue`

- [ ] **Step 1: 创建执行页**

```vue
<!-- src/views/testplan/TestExecutionView.vue -->
<template>
  <div>
    <!-- 顶部进度概览 -->
    <el-card style="margin-bottom:16px">
      <el-row :gutter="24" align="middle">
        <el-col :span="12">
          <h3 style="margin:0">{{ plan?.name }}</h3>
          <el-tag :type="planStatusType(plan?.status)" style="margin-top:6px">
            {{ planStatusLabel(plan?.status) }}
          </el-tag>
        </el-col>
        <el-col :span="12">
          <el-row :gutter="16" style="text-align:center">
            <el-col :span="6">
              <div style="font-size:24px;font-weight:bold">{{ plan?.totalCount }}</div>
              <div style="color:#666;font-size:12px">总用例</div>
            </el-col>
            <el-col :span="6">
              <div style="font-size:24px;font-weight:bold;color:#409eff">{{ plan?.executedCount }}</div>
              <div style="color:#666;font-size:12px">已执行</div>
            </el-col>
            <el-col :span="6">
              <div style="font-size:24px;font-weight:bold;color:#67c23a">{{ plan?.passCount }}</div>
              <div style="color:#666;font-size:12px">通过</div>
            </el-col>
            <el-col :span="6">
              <div style="font-size:24px;font-weight:bold;color:#f56c6c">{{ plan?.failCount }}</div>
              <div style="color:#666;font-size:12px">失败</div>
            </el-col>
          </el-row>
          <el-progress :percentage="progressPercent" style="margin-top:12px" />
        </el-col>
      </el-row>
    </el-card>

    <!-- 用例执行列表 -->
    <el-card>
      <el-table :data="executions" border v-loading="loading">
        <el-table-column prop="moduleName" label="模块" width="110" />
        <el-table-column label="用例标题" min-width="180">
          <template #default="{ row }">
            <el-popover placement="right" :width="400" trigger="hover">
              <template #reference>
                <span style="cursor:pointer;color:#409eff">{{ row.testCaseTitle }}</span>
              </template>
              <div>
                <div style="font-weight:bold;margin-bottom:8px">测试步骤</div>
                <div style="white-space:pre-line;color:#333">{{ row.steps }}</div>
                <div style="font-weight:bold;margin:8px 0 4px">预期结果</div>
                <div style="color:#333">{{ row.expectedResult }}</div>
              </div>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="80">
          <template #default="{ row }">
            <el-tag :type="{ HIGH:'danger', MEDIUM:'warning', LOW:'info' }[row.priority]" size="small">
              {{ { HIGH:'高', MEDIUM:'中', LOW:'低' }[row.priority] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="执行结果" width="180">
          <template #default="{ row }">
            <el-select v-if="row.result === 'PENDING' || editing === row.id"
                       v-model="row._newResult" placeholder="选择结果" size="small" style="width:130px">
              <el-option label="通过" value="PASS" />
              <el-option label="失败" value="FAIL" />
              <el-option label="阻塞" value="BLOCKED" />
              <el-option label="跳过" value="SKIP" />
            </el-select>
            <el-tag v-else :type="resultType(row.result)" size="small">
              {{ resultLabel(row.result) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="150">
          <template #default="{ row }">
            <el-input v-if="row.result === 'PENDING' || editing === row.id"
                      v-model="row._remark" size="small" placeholder="填写备注" />
            <span v-else style="color:#666;font-size:13px">{{ row.remark }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button v-if="row.result === 'PENDING' || editing === row.id"
                       type="primary" size="small" :loading="submitting === row.id"
                       @click="submitExecution(row)">提交</el-button>
            <el-button v-else text size="small" @click="startEdit(row)">重新执行</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getTestPlan, getExecutions, updateExecution } from '@/api/testplan'

const route = useRoute()
const projectId = route.params.id
const planId = route.params.planId

const plan = ref(null)
const executions = ref([])
const loading = ref(false)
const submitting = ref(null)
const editing = ref(null)

const progressPercent = computed(() => {
  if (!plan.value?.totalCount) return 0
  return Math.round((plan.value.executedCount / plan.value.totalCount) * 100)
})

const resultLabel = (r) => ({ PASS: '通过', FAIL: '失败', BLOCKED: '阻塞', SKIP: '跳过', PENDING: '待执行' }[r] || r)
const resultType = (r) => ({ PASS: 'success', FAIL: 'danger', BLOCKED: 'warning', SKIP: 'info', PENDING: '' }[r] || '')
const planStatusLabel = (s) => ({ PENDING: '待开始', RUNNING: '执行中', COMPLETED: '已完成' }[s] || s)
const planStatusType = (s) => ({ PENDING: 'info', RUNNING: 'warning', COMPLETED: 'success' }[s] || '')

async function load() {
  loading.value = true
  try {
    const [planRes, execRes] = await Promise.all([
      getTestPlan(projectId, planId),
      getExecutions(projectId, planId)
    ])
    plan.value = planRes.data
    executions.value = execRes.data.map(e => ({ ...e, _newResult: e.result === 'PENDING' ? '' : e.result, _remark: e.remark || '' }))
  } finally {
    loading.value = false
  }
}

function startEdit(row) {
  editing.value = row.id
  row._newResult = row.result
  row._remark = row.remark || ''
}

async function submitExecution(row) {
  if (!row._newResult) { ElMessage.warning('请选择执行结果'); return }
  submitting.value = row.id
  try {
    await updateExecution(projectId, planId, row.id, { result: row._newResult, remark: row._remark })
    editing.value = null
    await load()
    ElMessage.success('执行结果已提交')
  } finally {
    submitting.value = null
  }
}

onMounted(load)
</script>
```

- [ ] **Step 2: 提交**

```bash
git add src/views/testplan/TestExecutionView.vue
git commit -m "feat: add UAT execution view with inline result submission"
```

---

## Task 14：运行完整测试并验收

- [ ] **Step 1: 运行后端所有测试**

```bash
cd uat-backend
mvn test
```
预期：所有测试 PASS，包括 Phase 1 的测试

- [ ] **Step 2: 检查前端编译**

```bash
cd uat-frontend
npm run build
```
预期：BUILD 成功，无报错

- [ ] **Step 3: 提交**

```bash
cd uat-backend
git add .
git commit -m "test: verify all Phase 2 tests pass"

cd ../uat-frontend
git add .
git commit -m "feat: complete Phase 2 test core frontend"
```

---

## 验收标准

Phase 2 完成后，系统应满足：

- [ ] 测试人员可手工创建测试用例，填写步骤、预期结果、优先级、关联需求章节
- [ ] 上传 Excel 文件，解析预览后批量导入用例
- [ ] 可从其他项目已发布用例中选择并复制到当前项目
- [ ] 修改用例后，旧版本内容保存在版本历史中可查看
- [ ] 创建测试计划时可按模块筛选并选取用例
- [ ] 执行页逐条展示用例步骤（hover 弹出），可提交通过/失败/阻塞/跳过
- [ ] 执行进度实时更新（已执行数/通过数/失败数/进度条）
- [ ] 全部用例执行完毕后计划状态自动变为「已完成」
- [ ] 执行失败时 issueId 字段预留（Phase 3 填充关联缺陷）
