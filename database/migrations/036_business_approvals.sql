USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_approval
 ADD business_type VARCHAR(32) NULL,
 ADD order_id BIGINT NULL,
 ADD reference_id BIGINT NULL,
 ADD applicant_id BIGINT UNSIGNED NULL,
 ADD approver_id BIGINT UNSIGNED NULL,
 ADD before_amount DECIMAL(14,2) NULL,
 ADD requested_amount DECIMAL(14,2) NULL,
 ADD reason VARCHAR(1000) NULL,
 ADD fingerprint VARCHAR(64) NULL,
 ADD snapshot JSON NULL,
 ADD reviewer_id BIGINT UNSIGNED NULL,
 ADD reviewed_at DATETIME NULL,
 ADD opinion VARCHAR(1000) NULL,
 ADD active_key VARCHAR(100) GENERATED ALWAYS AS (CASE WHEN business_type IS NOT NULL AND status IN('审批中','已通过') THEN CONCAT(business_type,':',reference_id) ELSE NULL END) STORED,
 ADD UNIQUE KEY uq_approval_active(active_key),
 ADD KEY idx_approval_assignee(approver_id,status),
 ADD KEY idx_approval_order(order_id),
 ADD CONSTRAINT fk_approval_order FOREIGN KEY(order_id) REFERENCES crm_sales_order(id);
CREATE TABLE crm_approval_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 approval_id BIGINT UNSIGNED NOT NULL,
 action VARCHAR(60) NOT NULL,
 reason VARCHAR(1000) NOT NULL,
 operator_id BIGINT UNSIGNED NULL,
 operator_name VARCHAR(100) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_approval_event FOREIGN KEY(approval_id) REFERENCES crm_approval(id),
 KEY idx_approval_event(approval_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 仅接入确有待处理单据的历史申请，不补造已经发生的审批事实。
INSERT INTO crm_approval(type,title,applicant,status,business_type,order_id,reference_id,applicant_id,before_amount,requested_amount,reason,created_at)
 SELECT '退货审核',CONCAT(o.order_no,' · 退货审核'),r.applicant_name,'审批中','RETURN',o.id,r.id,r.applicant_id,o.payable_amount,r.refund_amount,r.reason,r.created_at
 FROM crm_order_return r JOIN crm_sales_order o ON o.id=r.order_id WHERE r.status='待审核';
INSERT INTO crm_approval(type,title,applicant,status,business_type,order_id,reference_id,applicant_id,before_amount,requested_amount,reason,created_at)
 SELECT '退款授权',CONCAT(o.order_no,' · 退款授权'),r.applicant_name,'审批中','REFUND',o.id,r.id,r.applicant_id,o.payable_amount,r.refund_amount,CONCAT('退货已验收，结算授权上限为退货减免总额；',r.reason),r.updated_at
 FROM crm_order_return r JOIN crm_sales_order o ON o.id=r.order_id WHERE r.status='待退款';
UPDATE sys_permission SET status=1 WHERE code IN('approval','approval:list');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
 SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE r.code IN('ROLE_ADMIN','ROLE_SALES_MANAGER','ROLE_SALESPERSON','ROLE_OPERATOR','ROLE_FINANCE','ROLE_ORDER_SPECIALIST','ROLE_PRODUCT_ADMIN') AND p.code IN('approval','approval:list');

