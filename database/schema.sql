-- MySQL 8.0: CRM organization and RBAC schema.
CREATE DATABASE IF NOT EXISTS crm CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE crm;

CREATE TABLE IF NOT EXISTS sys_department (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  parent_id BIGINT UNSIGNED NULL,
  name VARCHAR(100) NOT NULL,
  manager VARCHAR(100) NULL COMMENT '负责人姓名，与当前页面自由输入一致',
  code VARCHAR(64) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_department_code (code),
  KEY idx_department_parent_sort (parent_id, sort_order),
  CONSTRAINT fk_department_parent FOREIGN KEY (parent_id) REFERENCES sys_department(id) ON DELETE RESTRICT,
  CONSTRAINT chk_department_status CHECK (status IN (0,1))
) ENGINE=InnoDB COMMENT='部门';

CREATE TABLE IF NOT EXISTS sys_employee (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  employee_no VARCHAR(64) NOT NULL,
  username VARCHAR(64) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  avatar MEDIUMTEXT NULL COMMENT '缩放后的PNG头像data URI',
  name VARCHAR(100) NOT NULL,
  department_id BIGINT UNSIGNED NULL,
  mobile VARCHAR(32) NULL,
  email VARCHAR(254) NULL,
  position VARCHAR(100) NULL COMMENT '职务',
  wechat VARCHAR(100) NULL COMMENT '微信',
  birth DATE NULL COMMENT '出生日期',
  gender VARCHAR(2) NULL COMMENT '男、女，NULL为未填写',
  remark VARCHAR(1000) NULL COMMENT '备注',
  employment_status TINYINT NOT NULL DEFAULT 1 COMMENT '1在职 0离职，与账号状态分开',
  status TINYINT NOT NULL DEFAULT 1,
  last_login_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_employee_no (employee_no),
  UNIQUE KEY uk_employee_username (username),
  KEY idx_employee_department (department_id),
  KEY idx_employee_name (name),
  CONSTRAINT fk_employee_department FOREIGN KEY (department_id) REFERENCES sys_department(id) ON DELETE RESTRICT,
  CONSTRAINT chk_employee_status CHECK (status IN (0,1,2)),
  CONSTRAINT chk_employee_employment CHECK (employment_status IN (0,1)),
  CONSTRAINT chk_employee_gender CHECK (gender IS NULL OR gender IN ('男','女'))
) ENGINE=InnoDB COMMENT='员工';

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  code VARCHAR(64) NOT NULL,
  description VARCHAR(500) NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code),
  CONSTRAINT chk_role_status CHECK (status IN (0,1))
) ENGINE=InnoDB COMMENT='角色';

CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  parent_id BIGINT UNSIGNED NULL,
  name VARCHAR(100) NOT NULL,
  code VARCHAR(128) NOT NULL,
  type TINYINT NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_code (code),
  KEY idx_permission_parent_sort (parent_id, sort_order),
  CONSTRAINT fk_permission_parent FOREIGN KEY (parent_id) REFERENCES sys_permission(id) ON DELETE RESTRICT,
  CONSTRAINT chk_permission_type CHECK (type IN (1,2,3)),
  CONSTRAINT chk_permission_status CHECK (status IN (0,1))
) ENGINE=InnoDB COMMENT='权限：type 1分组 2页面 3操作';

CREATE TABLE IF NOT EXISTS sys_employee_role (
  employee_id BIGINT UNSIGNED NOT NULL,
  role_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (employee_id, role_id),
  KEY idx_employee_role_role (role_id),
  CONSTRAINT fk_employee_role_employee FOREIGN KEY (employee_id) REFERENCES sys_employee(id) ON DELETE CASCADE,
  CONSTRAINT fk_employee_role_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='员工角色关联';

CREATE TABLE IF NOT EXISTS sys_role_permission (
  role_id BIGINT UNSIGNED NOT NULL,
  permission_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (role_id, permission_id),
  KEY idx_role_permission_permission (permission_id),
  CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
  CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES sys_permission(id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='角色权限关联';
