USE crm;
SET NAMES utf8mb4;
CREATE TABLE crm_inventory_adjustment (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 request_key VARCHAR(64) NOT NULL UNIQUE,
 product_id BIGINT UNSIGNED NOT NULL,
 product_name VARCHAR(200) NOT NULL,
 action VARCHAR(20) NOT NULL,
 stock_before INT NULL,
 stock_after INT NOT NULL,
 reserved_before INT NOT NULL,
 log_version BIGINT NOT NULL,
 quantity INT NOT NULL,
 reason VARCHAR(500) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '待审批',
 applicant_id BIGINT UNSIGNED NOT NULL,
 applicant_name VARCHAR(100) NOT NULL,
 approver_id BIGINT UNSIGNED NOT NULL,
 approver_name VARCHAR(100) NOT NULL,
 reviewer_id BIGINT UNSIGNED NULL,
 reviewer_name VARCHAR(100) NULL,
 opinion VARCHAR(500) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 reviewed_at DATETIME NULL,
 active_product BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status='待审批' THEN product_id ELSE NULL END) STORED,
 UNIQUE KEY uq_adjustment_pending(active_product),KEY idx_adjustment_queue(approver_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点、报损和手工调整申请，审批后生效';
CREATE TABLE crm_inventory_adjustment_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 adjustment_id BIGINT UNSIGNED NOT NULL,
 action VARCHAR(30) NOT NULL,
 reason VARCHAR(500) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL,
 operator_name VARCHAR(100) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(adjustment_id) REFERENCES crm_inventory_adjustment(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
ALTER TABLE crm_inventory_log ADD adjustment_id BIGINT UNSIGNED NULL, ADD INDEX idx_log_adjustment(adjustment_id);
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.code='ROLE_PRODUCT_ADMIN' AND p.code IN ('approval','approval:list');
