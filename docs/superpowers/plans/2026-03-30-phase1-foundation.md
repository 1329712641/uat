# UAT平台 Phase 1：基础框架 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 搭建可登录、可创建项目的 UAT 平台基础框架，包含前后端脚手架、数据库设计、JWT 认证、用户/角色管理、项目管理、成员管理、需求文档上传。

**Architecture:** 前端 Vue 3 SPA + 后端 Spring Boot 3 单体服务，前后端分离通过 REST API 通信。后端使用 Spring Security + JWT 实现无状态认证，MyBatis-Plus 操作 MySQL，MinIO 存储文件，Redis 缓存 JWT 黑名单。

**Tech Stack:** Vue 3 + Element Plus + Pinia + Vue Router 4 / Spring Boot 3 + Spring Security + JWT + MyBatis-Plus + MySQL 8 + Redis + MinIO

---

## 文件结构

### 后端（`uat-backend/`）

```
uat-backend/
├── src/main/java/com/uat/
│   ├── UatApplication.java                          # 启动类
│   ├── common/
│   │   ├── Result.java                              # 统一响应体
│   │   ├── PageResult.java                          # 分页响应体
│   │   ├── exception/GlobalExceptionHandler.java    # 全局异常处理
│   │   └── enums/
│   │       ├── RoleEnum.java                        # 角色枚举
│   │       └── ProjectStatusEnum.java               # 项目状态枚举
│   ├── config/
│   │   ├── SecurityConfig.java                      # Spring Security 配置
│   │   ├── MinioConfig.java                         # MinIO 配置
│   │   └── MybatisPlusConfig.java                   # 分页插件配置
│   ├── security/
│   │   ├── JwtUtil.java                             # JWT 工具类
│   │   ├── JwtAuthFilter.java                       # JWT 拦截过滤器
│   │   └── UserDetailsServiceImpl.java              # 用户认证实现
│   ├── module/
│   │   ├── auth/
│   │   │   ├── AuthController.java                  # 登录/登出接口
│   │   │   ├── AuthService.java
│   │   │   └── dto/LoginRequest.java
│   │   ├── user/
│   │   │   ├── UserController.java                  # 用户 CRUD 接口
│   │   │   ├── UserService.java
│   │   │   ├── UserMapper.java
│   │   │   ├── entity/User.java
│   │   │   └── dto/
│   │   │       ├── CreateUserRequest.java
│   │   │       └── UserVO.java
│   │   ├── project/
│   │   │   ├── ProjectController.java               # 项目 CRUD 接口
│   │   │   ├── ProjectService.java
│   │   │   ├── ProjectMapper.java
│   │   │   ├── entity/Project.java
│   │   │   ├── entity/ProjectMember.java
│   │   │   ├── entity/RequirementDoc.java
│   │   │   └── dto/
│   │   │       ├── CreateProjectRequest.java
│   │   │       ├── ProjectVO.java
│   │   │       └── ProjectMemberRequest.java
│   │   └── file/
│   │       ├── FileController.java                  # 文件上传/预览接口
│   │       └── FileService.java
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   └── mapper/                                      # MyBatis XML（如需）
└── src/test/java/com/uat/
    ├── auth/AuthControllerTest.java
    ├── user/UserServiceTest.java
    └── project/ProjectServiceTest.java
```

### 前端（`uat-frontend/`）

```
uat-frontend/
├── src/
│   ├── main.js
│   ├── App.vue
│   ├── router/index.js                              # 路由定义（含权限守卫）
│   ├── stores/
│   │   ├── auth.js                                  # 登录态、用户信息、token
│   │   └── project.js                               # 当前项目上下文
│   ├── api/
│   │   ├── request.js                               # Axios 实例（拦截器）
│   │   ├── auth.js                                  # 登录/登出 API
│   │   ├── user.js                                  # 用户管理 API
│   │   ├── project.js                               # 项目管理 API
│   │   └── file.js                                  # 文件上传 API
│   ├── views/
│   │   ├── login/LoginView.vue                      # 登录页
│   │   ├── layout/LayoutView.vue                    # 主布局（侧边栏+顶栏）
│   │   ├── dashboard/DashboardView.vue              # 首页/项目概览
│   │   ├── project/
│   │   │   ├── ProjectListView.vue                  # 项目列表
│   │   │   ├── ProjectCreateView.vue                # 创建项目
│   │   │   ├── ProjectDetailView.vue                # 项目详情（含成员/文档）
│   │   │   └── components/
│   │   │       ├── MemberTable.vue                  # 成员列表组件
│   │   │       └── RequirementDocList.vue           # 需求文档列表组件
│   │   └── admin/
│   │       └── UserManageView.vue                   # 用户管理（超管）
│   └── utils/
│       └── permission.js                            # 角色权限判断工具
└── vite.config.js
```

---

## Task 1：初始化后端项目

**Files:**
- Create: `uat-backend/pom.xml`
- Create: `uat-backend/src/main/resources/application.yml`
- Create: `uat-backend/src/main/java/com/uat/UatApplication.java`

- [ ] **Step 1: 使用 Spring Initializr 创建项目**

访问 https://start.spring.io 或使用 IDE，选择：
- Project: Maven
- Language: Java 17
- Spring Boot: 3.2.x
- Group: `com.uat`，Artifact: `uat-backend`
- Dependencies: Spring Web, Spring Security, Spring Data Redis, MyBatis Plus（手动加），Validation, Lombok

- [ ] **Step 2: 配置 pom.xml 依赖**

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-redis</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>com.baomidou</groupId>
        <artifactId>mybatis-plus-boot-starter</artifactId>
        <version>3.5.5</version>
    </dependency>
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
    </dependency>
    <dependency>
        <groupId>io.minio</groupId>
        <artifactId>minio</artifactId>
        <version>8.5.7</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>0.12.3</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>0.12.3</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>0.12.3</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.security</groupId>
        <artifactId>spring-security-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

- [ ] **Step 3: 配置 application.yml**

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/uat_platform?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver
  data:
    redis:
      host: localhost
      port: 6379
      database: 0
  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket: uat-files

jwt:
  secret: your-256-bit-secret-key-here-must-be-long-enough
  expiration: 86400000  # 24小时

server:
  port: 8080
```

- [ ] **Step 4: 创建启动类**

```java
// src/main/java/com/uat/UatApplication.java
package com.uat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class UatApplication {
    public static void main(String[] args) {
        SpringApplication.run(UatApplication.class, args);
    }
}
```

- [ ] **Step 5: 验证项目能启动（暂时关闭 Security 自动配置）**

在 application.yml 临时添加：
```yaml
spring:
  autoconfigure:
    exclude: org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
```

运行：`mvn spring-boot:run`
预期：控制台输出 `Started UatApplication` 无报错

- [ ] **Step 6: 提交**

```bash
git init
git add .
git commit -m "feat: initialize Spring Boot 3 backend project"
```

---

## Task 2：数据库设计与初始化

**Files:**
- Create: `uat-backend/src/main/resources/sql/init.sql`

- [ ] **Step 1: 创建数据库**

```sql
CREATE DATABASE uat_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE uat_platform;
```

- [ ] **Step 2: 创建用户表**

```sql
CREATE TABLE `sys_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号',
  `password`    VARCHAR(100) NOT NULL COMMENT 'BCrypt密码',
  `real_name`   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
  `email`       VARCHAR(100) COMMENT '邮箱',
  `system_role` VARCHAR(30)  NOT NULL COMMENT '系统角色: SUPER_ADMIN/QA_MANAGER',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  `deleted`     TINYINT      NOT NULL DEFAULT 0,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB COMMENT='系统用户';

INSERT INTO `sys_user` (`username`, `password`, `real_name`, `system_role`)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5', '超级管理员', 'SUPER_ADMIN');
-- 默认密码: admin123
```

- [ ] **Step 3: 创建项目表**

```sql
CREATE TABLE `project` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `name`         VARCHAR(100) NOT NULL COMMENT '项目名称',
  `version`      VARCHAR(50)  COMMENT '版本号',
  `client_name`  VARCHAR(100) COMMENT '客户名称',
  `description`  TEXT         COMMENT '项目描述',
  `status`       VARCHAR(20)  NOT NULL DEFAULT 'PREPARING' COMMENT 'PREPARING/ACTIVE/COMPLETED/ARCHIVED',
  `start_date`   DATE         COMMENT 'UAT开始日期',
  `end_date`     DATE         COMMENT 'UAT结束日期',
  `deleted`      TINYINT      NOT NULL DEFAULT 0,
  `created_by`   BIGINT       NOT NULL COMMENT '创建人',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB COMMENT='UAT项目';

CREATE TABLE `project_member` (
  `id`           BIGINT   NOT NULL AUTO_INCREMENT,
  `project_id`   BIGINT   NOT NULL,
  `user_id`      BIGINT   NOT NULL,
  `project_role` VARCHAR(30) NOT NULL COMMENT 'PROJECT_MANAGER/PRODUCT_MANAGER/TESTER/DEVELOPER/CLIENT',
  `created_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_user` (`project_id`, `user_id`)
) ENGINE=InnoDB COMMENT='项目成员';
```

- [ ] **Step 4: 创建需求文档表**

```sql
CREATE TABLE `requirement_doc` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`   BIGINT       NOT NULL,
  `file_name`    VARCHAR(200) NOT NULL COMMENT '原始文件名',
  `file_path`    VARCHAR(500) NOT NULL COMMENT 'MinIO存储路径',
  `file_size`    BIGINT       COMMENT '文件大小(字节)',
  `version`      VARCHAR(50)  COMMENT '版本号',
  `uploaded_by`  BIGINT       NOT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB COMMENT='需求文档';
```

- [ ] **Step 5: 创建自定义流转配置表**

```sql
CREATE TABLE `workflow_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `project_id`   BIGINT       NOT NULL UNIQUE,
  `custom_nodes` JSON         COMMENT '自定义状态节点JSON数组',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB COMMENT='项目流转配置';
```

- [ ] **Step 6: 提交**

```bash
git add src/main/resources/sql/init.sql
git commit -m "feat: add database schema for users, projects, members, docs"
```

---

## Task 3：统一响应体与全局异常

**Files:**
- Create: `src/main/java/com/uat/common/Result.java`
- Create: `src/main/java/com/uat/common/PageResult.java`
- Create: `src/main/java/com/uat/common/exception/BizException.java`
- Create: `src/main/java/com/uat/common/exception/GlobalExceptionHandler.java`

- [ ] **Step 1: 创建统一响应体**

```java
// src/main/java/com/uat/common/Result.java
package com.uat.common;

import lombok.Data;

@Data
public class Result<T> {
    private int code;
    private String message;
    private T data;

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.code = 200;
        r.message = "success";
        r.data = data;
        return r;
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> r = new Result<>();
        r.code = code;
        r.message = message;
        return r;
    }

    public static <T> Result<T> fail(String message) {
        return fail(500, message);
    }
}
```

- [ ] **Step 2: 创建分页响应体**

```java
// src/main/java/com/uat/common/PageResult.java
package com.uat.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private long total;
    private long pages;
    private long current;
    private long size;
    private List<T> records;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.total = page.getTotal();
        r.pages = page.getPages();
        r.current = page.getCurrent();
        r.size = page.getSize();
        r.records = page.getRecords();
        return r;
    }
}
```

- [ ] **Step 3: 创建业务异常类**

```java
// src/main/java/com/uat/common/exception/BizException.java
package com.uat.common.exception;

import lombok.Getter;

@Getter
public class BizException extends RuntimeException {
    private final int code;

    public BizException(String message) {
        super(message);
        this.code = 400;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
```

- [ ] **Step 4: 创建全局异常处理器**

```java
// src/main/java/com/uat/common/exception/GlobalExceptionHandler.java
package com.uat.common.exception;

import com.uat.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public Result<?> handleBizException(BizException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidation(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldErrors().get(0);
        return Result.fail(400, fieldError.getField() + ": " + fieldError.getDefaultMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("未预期异常", e);
        return Result.fail(500, "服务器内部错误");
    }
}
```

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/uat/common/
git commit -m "feat: add unified Result, PageResult and global exception handler"
```

---

## Task 4：JWT 认证与 Spring Security 配置

**Files:**
- Create: `src/main/java/com/uat/security/JwtUtil.java`
- Create: `src/main/java/com/uat/security/JwtAuthFilter.java`
- Create: `src/main/java/com/uat/security/UserDetailsServiceImpl.java`
- Create: `src/main/java/com/uat/config/SecurityConfig.java`

- [ ] **Step 1: 创建枚举**

```java
// src/main/java/com/uat/common/enums/RoleEnum.java
package com.uat.common.enums;

public enum RoleEnum {
    SUPER_ADMIN, QA_MANAGER, PROJECT_MANAGER, PRODUCT_MANAGER, TESTER, DEVELOPER, CLIENT
}
```

- [ ] **Step 2: 创建 User 实体**

```java
// src/main/java/com/uat/module/user/entity/User.java
package com.uat.module.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String email;
    private String systemRole;
    private Integer status;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 3: 创建 UserMapper**

```java
// src/main/java/com/uat/module/user/UserMapper.java
package com.uat.module.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {}
```

- [ ] **Step 4: 创建 JwtUtil**

```java
// src/main/java/com/uat/security/JwtUtil.java
package com.uat.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(Long userId, String username, String role) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser().verifyWith(getKey()).build()
                .parseSignedClaims(token).getPayload();
    }

    public boolean isValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }
}
```

- [ ] **Step 5: 创建 UserDetailsServiceImpl**

```java
// src/main/java/com/uat/security/UserDetailsServiceImpl.java
package com.uat.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username).eq(User::getStatus, 1)
        );
        if (user == null) throw new UsernameNotFoundException("用户不存在或已禁用");
        return new org.springframework.security.core.userdetails.User(
            user.getUsername(),
            user.getPassword(),
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getSystemRole()))
        );
    }
}
```

- [ ] **Step 6: 创建 JwtAuthFilter**

```java
// src/main/java/com/uat/security/JwtAuthFilter.java
package com.uat.security;

import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtUtil.isValid(token)) {
                Claims claims = jwtUtil.parseToken(token);
                Long userId = Long.valueOf(claims.getSubject());
                String role = claims.get("role", String.class);
                User user = userMapper.selectById(userId);
                if (user != null && user.getStatus() == 1) {
                    var auth = new UsernamePasswordAuthenticationToken(
                        user, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
```

- [ ] **Step 7: 创建 SecurityConfig**

```java
// src/main/java/com/uat/config/SecurityConfig.java
package com.uat.config;

import com.uat.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers("/api/admin/**").hasRole("SUPER_ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
```

- [ ] **Step 8: 移除 application.yml 中的 Security 排除配置**

删除 Task 1 Step 5 中临时添加的：
```yaml
spring:
  autoconfigure:
    exclude: org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
```

- [ ] **Step 9: 验证编译通过**

```bash
mvn compile
```
预期：BUILD SUCCESS，无编译错误

- [ ] **Step 10: 提交**

```bash
git add src/main/java/com/uat/security/ src/main/java/com/uat/config/SecurityConfig.java
git commit -m "feat: add JWT authentication and Spring Security config"
```

---

## Task 5：登录接口

**Files:**
- Create: `src/main/java/com/uat/module/auth/AuthController.java`
- Create: `src/main/java/com/uat/module/auth/AuthService.java`
- Create: `src/main/java/com/uat/module/auth/dto/LoginRequest.java`
- Test: `src/test/java/com/uat/auth/AuthControllerTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/auth/AuthControllerTest.java
package com.uat.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uat.module.auth.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void loginSuccess() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("admin123");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void loginFail_wrongPassword() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("wrong");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=AuthControllerTest
```
预期：FAIL，`LoginRequest` / `AuthController` 不存在

- [ ] **Step 3: 创建 LoginRequest DTO**

```java
// src/main/java/com/uat/module/auth/dto/LoginRequest.java
package com.uat.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
}
```

- [ ] **Step 4: 创建 AuthService**

```java
// src/main/java/com/uat/module/auth/AuthService.java
package com.uat.module.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.uat.common.exception.BizException;
import com.uat.module.auth.dto.LoginRequest;
import com.uat.module.user.UserMapper;
import com.uat.module.user.entity.User;
import com.uat.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(LoginRequest req) {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()).eq(User::getStatus, 1)
        );
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(400, "用户名或密码错误");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getSystemRole());
        return Map.of(
            "token", token,
            "userId", user.getId(),
            "username", user.getUsername(),
            "realName", user.getRealName(),
            "role", user.getSystemRole()
        );
    }
}
```

- [ ] **Step 5: 创建 AuthController**

```java
// src/main/java/com/uat/module/auth/AuthController.java
package com.uat.module.auth;

import com.uat.common.Result;
import com.uat.module.auth.dto.LoginRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }
}
```

- [ ] **Step 6: 运行测试，确认通过**

```bash
mvn test -Dtest=AuthControllerTest
```
预期：两个测试均 PASS

- [ ] **Step 7: 提交**

```bash
git add src/main/java/com/uat/module/auth/ src/test/java/com/uat/auth/
git commit -m "feat: add login API with JWT token response"
```

---

## Task 6：用户管理接口（超管功能）

**Files:**
- Create: `src/main/java/com/uat/module/user/UserService.java`
- Create: `src/main/java/com/uat/module/user/UserController.java`
- Create: `src/main/java/com/uat/module/user/dto/CreateUserRequest.java`
- Create: `src/main/java/com/uat/module/user/dto/UserVO.java`
- Test: `src/test/java/com/uat/user/UserServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/user/UserServiceTest.java
package com.uat.user;

import com.uat.common.exception.BizException;
import com.uat.module.user.UserService;
import com.uat.module.user.dto.CreateUserRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class UserServiceTest {

    @Autowired UserService userService;

    @Test
    void createUser_success() {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("tester01");
        req.setPassword("Test@1234");
        req.setRealName("测试员一");
        req.setEmail("tester01@test.com");
        req.setSystemRole("TESTER");

        var vo = userService.createUser(req);
        assertThat(vo.getUsername()).isEqualTo("tester01");
        assertThat(vo.getRealName()).isEqualTo("测试员一");
    }

    @Test
    void createUser_duplicateUsername_throws() {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("admin");
        req.setPassword("Test@1234");
        req.setRealName("重复");
        req.setSystemRole("TESTER");

        assertThatThrownBy(() -> userService.createUser(req))
            .isInstanceOf(BizException.class)
            .hasMessageContaining("用户名已存在");
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=UserServiceTest
```
预期：FAIL，`UserService` 不存在

- [ ] **Step 3: 创建 DTO**

```java
// src/main/java/com/uat/module/user/dto/CreateUserRequest.java
package com.uat.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateUserRequest {
    @NotBlank private String username;
    @NotBlank private String password;
    @NotBlank private String realName;
    private String email;
    @NotBlank private String systemRole;
}
```

```java
// src/main/java/com/uat/module/user/dto/UserVO.java
package com.uat.module.user.dto;

import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private String systemRole;
    private Integer status;
}
```

- [ ] **Step 4: 创建 UserService**

```java
// src/main/java/com/uat/module/user/UserService.java
package com.uat.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.module.user.dto.CreateUserRequest;
import com.uat.module.user.dto.UserVO;
import com.uat.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserVO createUser(CreateUserRequest req) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername())) > 0) {
            throw new BizException("用户名已存在");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setEmail(req.getEmail());
        user.setSystemRole(req.getSystemRole());
        user.setStatus(1);
        userMapper.insert(user);
        return toVO(user);
    }

    public void toggleStatus(Long userId, int status) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BizException("用户不存在");
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public PageResult<UserVO> listUsers(int page, int size) {
        Page<User> p = userMapper.selectPage(new Page<>(page, size), new LambdaQueryWrapper<User>().orderByDesc(User::getCreatedAt));
        return PageResult.of(p.convert(this::toVO));
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        vo.setSystemRole(user.getSystemRole());
        vo.setStatus(user.getStatus());
        return vo;
    }
}
```

- [ ] **Step 5: 创建 UserController**

```java
// src/main/java/com/uat/module/user/UserController.java
package com.uat.module.user;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.user.dto.CreateUserRequest;
import com.uat.module.user.dto.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public Result<UserVO> create(@Valid @RequestBody CreateUserRequest req) {
        return Result.ok(userService.createUser(req));
    }

    @GetMapping
    public Result<PageResult<UserVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(userService.listUsers(page, size));
    }

    @PutMapping("/{id}/status")
    public Result<?> toggleStatus(@PathVariable Long id, @RequestParam int status) {
        userService.toggleStatus(id, status);
        return Result.ok();
    }
}
```

- [ ] **Step 6: 配置 MyBatis-Plus 分页插件**

```java
// src/main/java/com/uat/config/MybatisPlusConfig.java
package com.uat.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
```

- [ ] **Step 7: 运行测试，确认通过**

```bash
mvn test -Dtest=UserServiceTest
```
预期：两个测试均 PASS

- [ ] **Step 8: 提交**

```bash
git add src/main/java/com/uat/module/user/ src/test/java/com/uat/user/ src/main/java/com/uat/config/MybatisPlusConfig.java
git commit -m "feat: add user management API (create, list, toggle status)"
```

---

## Task 7：项目管理接口

**Files:**
- Create: `src/main/java/com/uat/module/project/entity/Project.java`
- Create: `src/main/java/com/uat/module/project/entity/ProjectMember.java`
- Create: `src/main/java/com/uat/module/project/ProjectMapper.java`
- Create: `src/main/java/com/uat/module/project/ProjectMemberMapper.java`
- Create: `src/main/java/com/uat/module/project/ProjectService.java`
- Create: `src/main/java/com/uat/module/project/ProjectController.java`
- Create: `src/main/java/com/uat/module/project/dto/CreateProjectRequest.java`
- Create: `src/main/java/com/uat/module/project/dto/ProjectVO.java`
- Test: `src/test/java/com/uat/project/ProjectServiceTest.java`

- [ ] **Step 1: 写失败测试**

```java
// src/test/java/com/uat/project/ProjectServiceTest.java
package com.uat.project;

import com.uat.module.project.ProjectService;
import com.uat.module.project.dto.CreateProjectRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class ProjectServiceTest {

    @Autowired ProjectService projectService;

    @Test
    void createProject_success() {
        CreateProjectRequest req = new CreateProjectRequest();
        req.setName("电商平台UAT");
        req.setVersion("v1.0");
        req.setClientName("某零售集团");

        var vo = projectService.createProject(req, 1L);
        assertThat(vo.getName()).isEqualTo("电商平台UAT");
        assertThat(vo.getStatus()).isEqualTo("PREPARING");
    }

    @Test
    void listProjects_returnsCreated() {
        CreateProjectRequest req = new CreateProjectRequest();
        req.setName("测试项目");
        req.setClientName("测试客户");
        projectService.createProject(req, 1L);

        var page = projectService.listProjects(1L, "SUPER_ADMIN", 1, 10);
        assertThat(page.getTotal()).isGreaterThan(0);
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -Dtest=ProjectServiceTest
```
预期：FAIL

- [ ] **Step 3: 创建实体类**

```java
// src/main/java/com/uat/module/project/entity/Project.java
package com.uat.module.project.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("project")
public class Project {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String version;
    private String clientName;
    private String description;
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
// src/main/java/com/uat/module/project/entity/ProjectMember.java
package com.uat.module.project.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("project_member")
public class ProjectMember {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long userId;
    private String projectRole;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

- [ ] **Step 4: 创建 Mapper**

```java
// src/main/java/com/uat/module/project/ProjectMapper.java
package com.uat.module.project;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.project.entity.Project;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProjectMapper extends BaseMapper<Project> {}
```

```java
// src/main/java/com/uat/module/project/ProjectMemberMapper.java
package com.uat.module.project;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.project.entity.ProjectMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProjectMemberMapper extends BaseMapper<ProjectMember> {}
```

- [ ] **Step 5: 创建 DTO**

```java
// src/main/java/com/uat/module/project/dto/CreateProjectRequest.java
package com.uat.module.project.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CreateProjectRequest {
    @NotBlank private String name;
    private String version;
    @NotBlank private String clientName;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
}
```

```java
// src/main/java/com/uat/module/project/dto/ProjectVO.java
package com.uat.module.project.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ProjectVO {
    private Long id;
    private String name;
    private String version;
    private String clientName;
    private String description;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 6: 创建 ProjectService**

```java
// src/main/java/com/uat/module/project/ProjectService.java
package com.uat.module.project;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.uat.common.PageResult;
import com.uat.common.exception.BizException;
import com.uat.module.project.dto.CreateProjectRequest;
import com.uat.module.project.dto.ProjectVO;
import com.uat.module.project.entity.Project;
import com.uat.module.project.entity.ProjectMember;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper memberMapper;

    @Transactional
    public ProjectVO createProject(CreateProjectRequest req, Long creatorId) {
        Project project = new Project();
        project.setName(req.getName());
        project.setVersion(req.getVersion());
        project.setClientName(req.getClientName());
        project.setDescription(req.getDescription());
        project.setStartDate(req.getStartDate());
        project.setEndDate(req.getEndDate());
        project.setStatus("PREPARING");
        project.setCreatedBy(creatorId);
        projectMapper.insert(project);

        // 创建者自动成为项目经理
        ProjectMember member = new ProjectMember();
        member.setProjectId(project.getId());
        member.setUserId(creatorId);
        member.setProjectRole("PROJECT_MANAGER");
        memberMapper.insert(member);

        return toVO(project);
    }

    public PageResult<ProjectVO> listProjects(Long userId, String systemRole, int page, int size) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<Project>().orderByDesc(Project::getCreatedAt);
        // SUPER_ADMIN 和 QA_MANAGER 可见全部项目
        if (!"SUPER_ADMIN".equals(systemRole) && !"QA_MANAGER".equals(systemRole)) {
            var memberProjectIds = memberMapper.selectList(
                new LambdaQueryWrapper<ProjectMember>().eq(ProjectMember::getUserId, userId)
            ).stream().map(ProjectMember::getProjectId).toList();
            if (memberProjectIds.isEmpty()) return PageResult.of(new Page<ProjectVO>());
            wrapper.in(Project::getId, memberProjectIds);
        }
        Page<Project> p = projectMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.convert(this::toVO));
    }

    public void updateStatus(Long projectId, String status) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) throw new BizException("项目不存在");
        project.setStatus(status);
        projectMapper.updateById(project);
    }

    private ProjectVO toVO(Project p) {
        ProjectVO vo = new ProjectVO();
        vo.setId(p.getId());
        vo.setName(p.getName());
        vo.setVersion(p.getVersion());
        vo.setClientName(p.getClientName());
        vo.setDescription(p.getDescription());
        vo.setStatus(p.getStatus());
        vo.setStartDate(p.getStartDate());
        vo.setEndDate(p.getEndDate());
        vo.setCreatedAt(p.getCreatedAt());
        return vo;
    }
}
```

- [ ] **Step 7: 创建 ProjectController**

```java
// src/main/java/com/uat/module/project/ProjectController.java
package com.uat.module.project;

import com.uat.common.PageResult;
import com.uat.common.Result;
import com.uat.module.project.dto.CreateProjectRequest;
import com.uat.module.project.dto.ProjectVO;
import com.uat.module.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    public Result<ProjectVO> create(@Valid @RequestBody CreateProjectRequest req,
                                    @AuthenticationPrincipal User user) {
        return Result.ok(projectService.createProject(req, user.getId()));
    }

    @GetMapping
    public Result<PageResult<ProjectVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User user) {
        return Result.ok(projectService.listProjects(user.getId(), user.getSystemRole(), page, size));
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        projectService.updateStatus(id, status);
        return Result.ok();
    }
}
```

- [ ] **Step 8: 运行测试，确认通过**

```bash
mvn test -Dtest=ProjectServiceTest
```
预期：两个测试均 PASS

- [ ] **Step 9: 提交**

```bash
git add src/main/java/com/uat/module/project/ src/test/java/com/uat/project/
git commit -m "feat: add project management API (create, list, update status)"
```

---

## Task 8：项目成员管理接口

**Files:**
- Modify: `src/main/java/com/uat/module/project/ProjectService.java`
- Create: `src/main/java/com/uat/module/project/dto/ProjectMemberRequest.java`
- Modify: `src/main/java/com/uat/module/project/ProjectController.java`

- [ ] **Step 1: 创建成员 DTO**

```java
// src/main/java/com/uat/module/project/dto/ProjectMemberRequest.java
package com.uat.module.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProjectMemberRequest {
    @NotNull private Long userId;
    @NotNull private String projectRole;
}
```

- [ ] **Step 2: 在 ProjectService 中添加成员管理方法**

在 `ProjectService.java` 中添加：

```java
@Transactional
public void addMember(Long projectId, Long userId, String projectRole) {
    if (projectMapper.selectById(projectId) == null) throw new BizException("项目不存在");
    if (memberMapper.selectCount(new LambdaQueryWrapper<ProjectMember>()
            .eq(ProjectMember::getProjectId, projectId)
            .eq(ProjectMember::getUserId, userId)) > 0) {
        throw new BizException("该用户已是项目成员");
    }
    ProjectMember member = new ProjectMember();
    member.setProjectId(projectId);
    member.setUserId(userId);
    member.setProjectRole(projectRole);
    memberMapper.insert(member);
}

public void removeMember(Long projectId, Long userId) {
    memberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
        .eq(ProjectMember::getProjectId, projectId)
        .eq(ProjectMember::getUserId, userId));
}

public List<ProjectMember> getMembers(Long projectId) {
    return memberMapper.selectList(
        new LambdaQueryWrapper<ProjectMember>().eq(ProjectMember::getProjectId, projectId)
    );
}
```

并在文件顶部添加 `import java.util.List;`

- [ ] **Step 3: 在 ProjectController 中添加成员接口**

在 `ProjectController.java` 中添加：

```java
@PostMapping("/{id}/members")
public Result<?> addMember(@PathVariable Long id,
                           @Valid @RequestBody ProjectMemberRequest req) {
    projectService.addMember(id, req.getUserId(), req.getProjectRole());
    return Result.ok();
}

@DeleteMapping("/{id}/members/{userId}")
public Result<?> removeMember(@PathVariable Long id, @PathVariable Long userId) {
    projectService.removeMember(id, userId);
    return Result.ok();
}

@GetMapping("/{id}/members")
public Result<?> listMembers(@PathVariable Long id) {
    return Result.ok(projectService.getMembers(id));
}
```

- [ ] **Step 4: 提交**

```bash
git add src/main/java/com/uat/module/project/
git commit -m "feat: add project member management API"
```

---

## Task 9：文件上传与预览（MinIO）

**Files:**
- Create: `src/main/java/com/uat/config/MinioConfig.java`
- Create: `src/main/java/com/uat/module/file/FileService.java`
- Create: `src/main/java/com/uat/module/file/FileController.java`
- Create: `src/main/java/com/uat/module/project/entity/RequirementDoc.java`
- Modify: `src/main/java/com/uat/module/project/ProjectService.java`

- [ ] **Step 1: 创建 MinIO 配置**

```java
// src/main/java/com/uat/config/MinioConfig.java
package com.uat.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {
    @Value("${minio.endpoint}") private String endpoint;
    @Value("${minio.access-key}") private String accessKey;
    @Value("${minio.secret-key}") private String secretKey;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
```

- [ ] **Step 2: 创建需求文档实体**

```java
// src/main/java/com/uat/module/project/entity/RequirementDoc.java
package com.uat.module.project.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("requirement_doc")
public class RequirementDoc {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String version;
    private Long uploadedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: 创建 RequirementDocMapper**

```java
// src/main/java/com/uat/module/project/RequirementDocMapper.java
package com.uat.module.project;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.uat.module.project.entity.RequirementDoc;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RequirementDocMapper extends BaseMapper<RequirementDoc> {}
```

- [ ] **Step 4: 创建 FileService**

```java
// src/main/java/com/uat/module/file/FileService.java
package com.uat.module.file;

import com.uat.common.exception.BizException;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class FileService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucket;

    public String upload(MultipartFile file, String folder) {
        try {
            ensureBucket();
            String ext = getExtension(file.getOriginalFilename());
            String objectName = folder + "/" + UUID.randomUUID() + "." + ext;
            minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());
            return objectName;
        } catch (Exception e) {
            throw new BizException("文件上传失败: " + e.getMessage());
        }
    }

    public String getPreviewUrl(String objectName) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .method(Method.GET)
                .expiry(2, TimeUnit.HOURS)
                .build());
        } catch (Exception e) {
            throw new BizException("获取预览链接失败");
        }
    }

    private void ensureBucket() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "bin";
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
```

- [ ] **Step 5: 创建 FileController（需求文档上传）**

```java
// src/main/java/com/uat/module/file/FileController.java
package com.uat.module.file;

import com.uat.common.Result;
import com.uat.module.project.ProjectService;
import com.uat.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/projects/{projectId}/docs")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;
    private final ProjectService projectService;

    @PostMapping
    public Result<?> uploadDoc(@PathVariable Long projectId,
                               @RequestParam MultipartFile file,
                               @RequestParam(required = false) String version,
                               @AuthenticationPrincipal User user) {
        String path = fileService.upload(file, "requirement/" + projectId);
        var doc = projectService.saveRequirementDoc(projectId, file.getOriginalFilename(),
                path, file.getSize(), version, user.getId());
        return Result.ok(doc);
    }

    @GetMapping
    public Result<?> listDocs(@PathVariable Long projectId) {
        return Result.ok(projectService.listRequirementDocs(projectId));
    }

    @GetMapping("/{docId}/preview")
    public Result<?> preview(@PathVariable Long projectId, @PathVariable Long docId) {
        String url = projectService.getDocPreviewUrl(projectId, docId);
        return Result.ok(url);
    }
}
```

- [ ] **Step 6: 在 ProjectService 中添加文档方法**

在 `ProjectService.java` 中注入 `RequirementDocMapper` 和 `FileService`，并添加：

```java
// 注入（构造函数注入，Lombok @RequiredArgsConstructor 自动处理）
private final RequirementDocMapper docMapper;
private final FileService fileService;

public RequirementDoc saveRequirementDoc(Long projectId, String fileName, String filePath,
                                          Long fileSize, String version, Long uploadedBy) {
    RequirementDoc doc = new RequirementDoc();
    doc.setProjectId(projectId);
    doc.setFileName(fileName);
    doc.setFilePath(filePath);
    doc.setFileSize(fileSize);
    doc.setVersion(version);
    doc.setUploadedBy(uploadedBy);
    docMapper.insert(doc);
    return doc;
}

public List<RequirementDoc> listRequirementDocs(Long projectId) {
    return docMapper.selectList(
        new LambdaQueryWrapper<RequirementDoc>()
            .eq(RequirementDoc::getProjectId, projectId)
            .orderByDesc(RequirementDoc::getCreatedAt)
    );
}

public String getDocPreviewUrl(Long projectId, Long docId) {
    RequirementDoc doc = docMapper.selectOne(
        new LambdaQueryWrapper<RequirementDoc>()
            .eq(RequirementDoc::getId, docId)
            .eq(RequirementDoc::getProjectId, projectId)
    );
    if (doc == null) throw new BizException("文档不存在");
    return fileService.getPreviewUrl(doc.getFilePath());
}
```

- [ ] **Step 7: 提交**

```bash
git add src/main/java/com/uat/config/MinioConfig.java src/main/java/com/uat/module/file/ src/main/java/com/uat/module/project/
git commit -m "feat: add requirement doc upload and preview via MinIO"
```

---

## Task 10：初始化前端项目

**Files:**
- Create: `uat-frontend/` (整个前端项目)

- [ ] **Step 1: 创建 Vue 3 项目**

```bash
npm create vue@latest uat-frontend
# 选择：
# ✔ Add TypeScript? No
# ✔ Add JSX Support? No
# ✔ Add Vue Router? Yes
# ✔ Add Pinia? Yes
# ✔ Add Vitest? Yes
# ✔ Add ESLint? Yes
```

- [ ] **Step 2: 安装依赖**

```bash
cd uat-frontend
npm install
npm install element-plus @element-plus/icons-vue axios echarts xlsx
```

- [ ] **Step 3: 配置 Element Plus 自动导入（vite.config.js）**

```js
// vite.config.js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({ resolvers: [ElementPlusResolver()] }),
    Components({ resolvers: [ElementPlusResolver()] }),
  ],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  server: {
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
})
```

安装插件：
```bash
npm install -D unplugin-auto-import unplugin-vue-components
```

- [ ] **Step 4: 配置 Axios 实例**

```js
// src/api/request.js
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const request = axios.create({ baseURL: '/api', timeout: 10000 })

request.interceptors.request.use(config => {
  const auth = useAuthStore()
  if (auth.token) config.headers.Authorization = `Bearer ${auth.token}`
  return config
})

request.interceptors.response.use(
  res => {
    if (res.data.code !== 200) {
      ElMessage.error(res.data.message || '操作失败')
      return Promise.reject(res.data)
    }
    return res.data
  },
  err => {
    if (err.response?.status === 403) {
      router.push('/login')
    }
    ElMessage.error(err.message || '网络错误')
    return Promise.reject(err)
  }
)

export default request
```

- [ ] **Step 5: 配置 Auth Store**

```js
// src/stores/auth.js
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => userInfo.value?.role || '')

  function setAuth(data) {
    token.value = data.token
    userInfo.value = { userId: data.userId, username: data.username, realName: data.realName, role: data.role }
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return { token, userInfo, isLoggedIn, role, setAuth, logout }
}, { persist: false })
```

- [ ] **Step 6: 提交**

```bash
cd uat-frontend
git add .
git commit -m "feat: initialize Vue 3 frontend with Element Plus, Pinia, Axios"
```

---

## Task 11：登录页与路由守卫

**Files:**
- Create: `src/views/login/LoginView.vue`
- Create: `src/views/layout/LayoutView.vue`
- Modify: `src/router/index.js`
- Create: `src/api/auth.js`

- [ ] **Step 1: 创建登录 API**

```js
// src/api/auth.js
import request from './request'

export const login = (data) => request.post('/auth/login', data)
```

- [ ] **Step 2: 创建登录页**

```vue
<!-- src/views/login/LoginView.vue -->
<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2>UAT 管理平台</h2>
      <el-form :model="form" :rules="rules" ref="formRef" @submit.prevent="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码"
                    prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading" style="width:100%">
            登录
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { login } from '@/api/auth'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名' }],
  password: [{ required: true, message: '请输入密码' }]
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    const res = await login(form)
    authStore.setAuth(res.data)
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f2f5;
}
.login-card { width: 380px; padding: 20px; }
h2 { text-align: center; margin-bottom: 24px; color: #333; }
</style>
```

- [ ] **Step 3: 创建主布局**

```vue
<!-- src/views/layout/LayoutView.vue -->
<template>
  <el-container style="height: 100vh">
    <el-aside width="220px" style="background:#001529">
      <div style="color:#fff;padding:20px;font-weight:bold;font-size:16px">UAT 平台</div>
      <el-menu router background-color="#001529" text-color="#ccc" active-text-color="#fff">
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/projects">项目管理</el-menu-item>
        <el-menu-item v-if="authStore.role === 'SUPER_ADMIN'" index="/admin/users">用户管理</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="display:flex;align-items:center;justify-content:flex-end;background:#fff;border-bottom:1px solid #eee">
        <span style="margin-right:16px">{{ authStore.userInfo?.realName }}</span>
        <el-button text @click="handleLogout">退出</el-button>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useAuthStore } from '@/stores/auth'
import { useRouter } from 'vue-router'

const authStore = useAuthStore()
const router = useRouter()

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
```

- [ ] **Step 4: 配置路由与权限守卫**

```js
// src/router/index.js
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes = [
  { path: '/login', component: () => import('@/views/login/LoginView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/views/layout/LayoutView.vue'),
    children: [
      { path: '', component: () => import('@/views/dashboard/DashboardView.vue') },
      { path: 'projects', component: () => import('@/views/project/ProjectListView.vue') },
      { path: 'projects/create', component: () => import('@/views/project/ProjectCreateView.vue') },
      { path: 'projects/:id', component: () => import('@/views/project/ProjectDetailView.vue') },
      { path: 'admin/users', component: () => import('@/views/admin/UserManageView.vue'), meta: { roles: ['SUPER_ADMIN'] } },
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isLoggedIn) return '/login'
  if (to.meta.roles && !to.meta.roles.includes(auth.role)) return '/'
})

export default router
```

- [ ] **Step 5: 提交**

```bash
git add src/
git commit -m "feat: add login page, main layout, and route guards"
```

---

## Task 12：项目列表与创建前端页面

**Files:**
- Create: `src/api/project.js`
- Create: `src/views/project/ProjectListView.vue`
- Create: `src/views/project/ProjectCreateView.vue`
- Create: `src/views/dashboard/DashboardView.vue`

- [ ] **Step 1: 创建项目 API**

```js
// src/api/project.js
import request from './request'

export const createProject = (data) => request.post('/projects', data)
export const listProjects = (params) => request.get('/projects', { params })
export const updateProjectStatus = (id, status) => request.put(`/projects/${id}/status`, null, { params: { status } })
export const listMembers = (id) => request.get(`/projects/${id}/members`)
export const addMember = (id, data) => request.post(`/projects/${id}/members`, data)
export const removeMember = (id, userId) => request.delete(`/projects/${id}/members/${userId}`)
```

- [ ] **Step 2: 创建项目列表页**

```vue
<!-- src/views/project/ProjectListView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>项目列表</h3>
      <el-button type="primary" @click="$router.push('/projects/create')">新建项目</el-button>
    </div>
    <el-table :data="projects" v-loading="loading" border>
      <el-table-column prop="name" label="项目名称" />
      <el-table-column prop="clientName" label="客户" width="150" />
      <el-table-column prop="version" label="版本" width="120" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="startDate" label="开始日期" width="130" />
      <el-table-column prop="endDate" label="结束日期" width="130" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button text type="primary" @click="$router.push(`/projects/${row.id}`)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination style="margin-top:16px" :total="total" v-model:current-page="page"
                   :page-size="20" @current-change="load" layout="total, prev, pager, next" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { listProjects } from '@/api/project'

const projects = ref([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)

const statusLabel = (s) => ({ PREPARING: '准备中', ACTIVE: '进行中', COMPLETED: '已完成', ARCHIVED: '已归档' }[s] || s)
const statusType = (s) => ({ PREPARING: 'info', ACTIVE: 'success', COMPLETED: '', ARCHIVED: 'warning' }[s] || '')

async function load() {
  loading.value = true
  try {
    const res = await listProjects({ page: page.value, size: 20 })
    projects.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
```

- [ ] **Step 3: 创建项目创建页**

```vue
<!-- src/views/project/ProjectCreateView.vue -->
<template>
  <el-card style="max-width:600px;margin:0 auto">
    <template #header>新建 UAT 项目</template>
    <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
      <el-form-item label="项目名称" prop="name">
        <el-input v-model="form.name" />
      </el-form-item>
      <el-form-item label="客户名称" prop="clientName">
        <el-input v-model="form.clientName" />
      </el-form-item>
      <el-form-item label="版本号">
        <el-input v-model="form.version" placeholder="如 v1.0" />
      </el-form-item>
      <el-form-item label="UAT周期">
        <el-date-picker v-model="dateRange" type="daterange"
                        start-placeholder="开始日期" end-placeholder="结束日期"
                        format="YYYY-MM-DD" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="项目描述">
        <el-input v-model="form.description" type="textarea" :rows="3" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSubmit">创建</el-button>
        <el-button @click="$router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createProject } from '@/api/project'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const dateRange = ref([])

const form = reactive({ name: '', clientName: '', version: '', description: '', startDate: '', endDate: '' })
const rules = {
  name: [{ required: true, message: '请输入项目名称' }],
  clientName: [{ required: true, message: '请输入客户名称' }]
}

watch(dateRange, (val) => {
  form.startDate = val?.[0] || ''
  form.endDate = val?.[1] || ''
})

async function handleSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await createProject(form)
    ElMessage.success('项目创建成功')
    router.push('/projects')
  } finally {
    loading.value = false
  }
}
</script>
```

- [ ] **Step 4: 创建首页 Dashboard（简单占位）**

```vue
<!-- src/views/dashboard/DashboardView.vue -->
<template>
  <div>
    <h3>欢迎回来，{{ authStore.userInfo?.realName }}</h3>
    <el-row :gutter="16" style="margin-top:24px">
      <el-col :span="6">
        <el-card shadow="hover">
          <div style="text-align:center">
            <div style="font-size:32px;font-weight:bold;color:#409eff">{{ stats.projectCount }}</div>
            <div style="color:#666;margin-top:8px">参与项目</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { reactive, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { listProjects } from '@/api/project'

const authStore = useAuthStore()
const stats = reactive({ projectCount: 0 })

onMounted(async () => {
  const res = await listProjects({ page: 1, size: 1 })
  stats.projectCount = res.data.total
})
</script>
```

- [ ] **Step 5: 提交**

```bash
git add src/
git commit -m "feat: add project list, create pages and dashboard"
```

---

## Task 13：用户管理前端页面

**Files:**
- Create: `src/api/user.js`
- Create: `src/views/admin/UserManageView.vue`

- [ ] **Step 1: 创建用户 API**

```js
// src/api/user.js
import request from './request'

export const createUser = (data) => request.post('/admin/users', data)
export const listUsers = (params) => request.get('/admin/users', { params })
export const toggleUserStatus = (id, status) => request.put(`/admin/users/${id}/status`, null, { params: { status } })
```

- [ ] **Step 2: 创建用户管理页**

```vue
<!-- src/views/admin/UserManageView.vue -->
<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h3>用户管理</h3>
      <el-button type="primary" @click="dialogVisible = true">新建用户</el-button>
    </div>
    <el-table :data="users" border v-loading="loading">
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="systemRole" label="系统角色" width="150" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button text :type="row.status === 1 ? 'danger' : 'success'"
                     @click="toggleStatus(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新建用户" width="480px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="角色" prop="systemRole">
          <el-select v-model="form.systemRole" style="width:100%">
            <el-option label="超级管理员" value="SUPER_ADMIN" />
            <el-option label="质量经理" value="QA_MANAGER" />
            <el-option label="项目经理" value="PROJECT_MANAGER" />
            <el-option label="产品经理" value="PRODUCT_MANAGER" />
            <el-option label="测试人员" value="TESTER" />
            <el-option label="开发人员" value="DEVELOPER" />
            <el-option label="客户" value="CLIENT" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreate">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, listUsers, toggleUserStatus } from '@/api/user'

const users = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()

const form = reactive({ username: '', realName: '', email: '', password: '', systemRole: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名' }],
  realName: [{ required: true, message: '请输入姓名' }],
  password: [{ required: true, message: '请输入密码' }],
  systemRole: [{ required: true, message: '请选择角色' }]
}

async function load() {
  loading.value = true
  try {
    const res = await listUsers({ page: 1, size: 100 })
    users.value = res.data.records
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await createUser(form)
    ElMessage.success('用户创建成功')
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确定要${newStatus === 0 ? '禁用' : '启用'}该用户吗？`)
  await toggleUserStatus(row.id, newStatus)
  ElMessage.success('操作成功')
  load()
}

onMounted(load)
</script>
```

- [ ] **Step 3: 提交**

```bash
git add src/
git commit -m "feat: add user management frontend page"
```

---

## Task 14：MyBatis-Plus 自动填充配置

**Files:**
- Create: `src/main/java/com/uat/config/MybatisPlusMetaHandler.java`

- [ ] **Step 1: 创建字段自动填充处理器**

```java
// src/main/java/com/uat/config/MybatisPlusMetaHandler.java
package com.uat.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class MybatisPlusMetaHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
```

- [ ] **Step 2: 运行完整测试套件**

```bash
mvn test
```
预期：所有测试 PASS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/uat/config/MybatisPlusMetaHandler.java
git commit -m "feat: add MyBatis-Plus auto-fill for createdAt/updatedAt"
```

---

## 验收标准

Phase 1 完成后，系统应满足：

- [ ] 后端启动无报错，端口 8080 正常响应
- [ ] `POST /api/auth/login` 返回 JWT token
- [ ] 携带 token 访问 `/api/projects` 返回项目列表
- [ ] 不携带 token 访问受保护接口返回 403
- [ ] 超管账号可调用 `/api/admin/users` 创建用户
- [ ] 非超管账号访问 `/api/admin/**` 返回 403
- [ ] 前端登录页正常显示，登录成功跳转首页
- [ ] 项目列表页显示已创建项目
- [ ] 创建项目表单提交成功后跳转列表页
- [ ] 用户管理页（超管可见）可创建并禁用用户
