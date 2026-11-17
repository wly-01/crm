USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_follow ADD COLUMN owner_id BIGINT UNSIGNED NULL COMMENT '实际跟进员工', ADD COLUMN next_contact_at DATETIME NULL COMMENT '下次联系时间';
CREATE TABLE crm_repurchase_plan (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, customer_id BIGINT UNSIGNED NOT NULL,
 product_id BIGINT UNSIGNED NOT NULL, cycle_days INT NOT NULL,
 first_due_date DATE NOT NULL, snooze_until DATE NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, remark VARCHAR(500) NOT NULL DEFAULT '',
 created_by BIGINT UNSIGNED NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_customer_product(customer_id,product_id),
 FOREIGN KEY(customer_id) REFERENCES crm_customer(id),
 FOREIGN KEY(product_id) REFERENCES crm_product(id)
) COMMENT='客户产品复购周期；基于已确认采购日期计算提醒';
