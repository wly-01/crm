USE crm;
SET NAMES utf8mb4;
CREATE TABLE crm_approval_rule (
 business_type VARCHAR(32) PRIMARY KEY,
 discount_floor DECIMAL(5,4) NOT NULL DEFAULT 0.85,
 reminder_hours INT NOT NULL DEFAULT 48,
 escalation_hours INT NOT NULL DEFAULT 96,
 stages JSON NOT NULL,
 revision INT NOT NULL DEFAULT 1,
 updated_by BIGINT UNSIGNED NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO crm_approval_rule(business_type,stages) VALUES
 ('ORDER_PRICE',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0))),
 ('PRICE_CHANGE',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0))),
 ('RETURN',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0))),
 ('REFUND',JSON_ARRAY(JSON_OBJECT('role','FINANCE','minAmount',0)));
ALTER TABLE crm_approval ADD rule_snapshot JSON NULL,ADD current_step INT NULL,ADD step_due_at DATETIME NULL,ADD last_reminded_at DATETIME NULL;
CREATE TABLE crm_approval_step (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 approval_id BIGINT UNSIGNED NOT NULL,
 sequence_no INT NOT NULL,
 role_code VARCHAR(20) NOT NULL,
 approver_id BIGINT UNSIGNED NOT NULL,
 status VARCHAR(20) NOT NULL,
 started_at DATETIME NULL,
 due_at DATETIME NULL,
 reviewer_id BIGINT UNSIGNED NULL,
 delegation_id BIGINT UNSIGNED NULL,
 opinion VARCHAR(1000) NULL,
 reviewed_at DATETIME NULL,
 CONSTRAINT fk_approval_step FOREIGN KEY(approval_id) REFERENCES crm_approval(id),
 UNIQUE KEY uq_approval_step(approval_id,sequence_no),KEY idx_step_queue(approver_id,status,due_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE crm_approval_delegation (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 principal_id BIGINT UNSIGNED NOT NULL,
 delegate_id BIGINT UNSIGNED NOT NULL,
 starts_at DATETIME NOT NULL,
 ends_at DATETIME NOT NULL,
 enabled TINYINT NOT NULL DEFAULT 1,
 reason VARCHAR(1000) NOT NULL,
 created_by BIGINT UNSIGNED NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 revoked_reason VARCHAR(1000) NULL,
 revoked_at DATETIME NULL,
 KEY idx_delegation(principal_id,enabled,starts_at,ends_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE crm_approval_setting_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 category VARCHAR(30) NOT NULL,
 reference_no VARCHAR(64) NOT NULL,
 reason VARCHAR(1000) NOT NULL,
 before_json JSON NULL,
 after_json JSON NULL,
 operator_id BIGINT UNSIGNED NOT NULL,
 operator_name VARCHAR(100) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 不为历史申请补造审批节点；旧申请按原单级流程处理。
UPDATE crm_approval_rule SET stages=JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','ADMIN','minAmount',50000)) WHERE business_type='ORDER_PRICE' AND revision=1;
UPDATE crm_approval_rule SET stages=JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','ADMIN','minAmount',5000)) WHERE business_type='PRICE_CHANGE' AND revision=1;
UPDATE crm_approval_rule SET stages=JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','ADMIN','minAmount',10000)) WHERE business_type='RETURN' AND revision=1;
UPDATE crm_approval_rule SET stages=JSON_ARRAY(JSON_OBJECT('role','FINANCE','minAmount',0),JSON_OBJECT('role','ADMIN','minAmount',5000)) WHERE business_type='REFUND' AND revision=1;

