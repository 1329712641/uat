USE uat_platform;

CREATE TABLE IF NOT EXISTS `test_case` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `module_name` VARCHAR(100) DEFAULT NULL,
  `title` VARCHAR(200) NOT NULL,
  `precondition` TEXT DEFAULT NULL,
  `steps` TEXT NOT NULL,
  `expected_result` TEXT NOT NULL,
  `priority` VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
  `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  `req_doc_ref` VARCHAR(200) DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `created_by` BIGINT NOT NULL,
  `updated_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_test_case_project` (`project_id`),
  KEY `idx_test_case_module` (`project_id`, `module_name`)
) ENGINE=InnoDB COMMENT='test cases';

CREATE TABLE IF NOT EXISTS `test_case_version` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `test_case_id` BIGINT NOT NULL,
  `version_no` INT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `precondition` TEXT DEFAULT NULL,
  `steps` TEXT NOT NULL,
  `expected_result` TEXT NOT NULL,
  `priority` VARCHAR(20) DEFAULT NULL,
  `status` VARCHAR(20) DEFAULT NULL,
  `changed_by` BIGINT NOT NULL,
  `changed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_test_case_version_case` (`test_case_id`)
) ENGINE=InnoDB COMMENT='test case history';

CREATE TABLE IF NOT EXISTS `test_plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `name` VARCHAR(200) NOT NULL,
  `description` TEXT DEFAULT NULL,
  `assignee_id` BIGINT DEFAULT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  `start_date` DATE DEFAULT NULL,
  `end_date` DATE DEFAULT NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `created_by` BIGINT NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_test_plan_project` (`project_id`)
) ENGINE=InnoDB COMMENT='test plans';

CREATE TABLE IF NOT EXISTS `test_execution` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `test_plan_id` BIGINT NOT NULL,
  `test_case_id` BIGINT NOT NULL,
  `result` VARCHAR(20) DEFAULT 'PENDING',
  `remark` TEXT DEFAULT NULL,
  `attachment_path` VARCHAR(500) DEFAULT NULL,
  `issue_id` BIGINT DEFAULT NULL,
  `executed_by` BIGINT DEFAULT NULL,
  `executed_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_test_execution_plan` (`test_plan_id`),
  UNIQUE KEY `uk_plan_case` (`test_plan_id`, `test_case_id`)
) ENGINE=InnoDB COMMENT='test executions';
