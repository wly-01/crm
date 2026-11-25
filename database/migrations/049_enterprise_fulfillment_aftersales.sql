USE crm;
SET NAMES utf8mb4;
INSERT IGNORE INTO sys_role(name,code,description) VALUES
('企业负责人','ROLE_ENTERPRISE_OWNER','企业经营查看与重大合同、订单业务审批；不执行财务和库存调整'),
('仓储发货人员','ROLE_WAREHOUSE','备货、分批发货、签收登记与退货验收'),
('售后人员','ROLE_AFTER_SALES','受理售后工单、跟进处理并发起退货申请；不审批或执行退款');
INSERT IGNORE INTO sys_permission(name,code,type,sort_order,status) VALUES
('仓储发货','fulfillment',2,65,1),('售后工单','aftersales',2,66,1);
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE
 (r.code='ROLE_WAREHOUSE' AND p.code IN ('fulfillment','todo')) OR
 (r.code='ROLE_AFTER_SALES' AND p.code IN ('aftersales','todo')) OR
 (r.code IN ('ROLE_ADMIN','ROLE_ENTERPRISE_OWNER') AND p.code IN ('fulfillment','aftersales')) OR
 (r.code IN ('ROLE_ORDER_SPECIALIST','ROLE_PRODUCT_ADMIN') AND p.code='fulfillment') OR
 (r.code='ROLE_ENTERPRISE_OWNER' AND (p.code IN ('dashboard','todo','target','order','approval','data','customer','clue') OR p.code LIKE 'dashboard:%' OR p.code LIKE 'data:%' OR p.code LIKE 'order:%' OR p.code LIKE 'approval:%' OR p.code LIKE 'customer:%' OR p.code LIKE 'clue:%'));

CREATE TABLE IF NOT EXISTS crm_after_sales_ticket (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 ticket_no VARCHAR(64) NOT NULL UNIQUE,
 request_key VARCHAR(64) NOT NULL UNIQUE,
 order_id BIGINT NOT NULL,
 type VARCHAR(30) NOT NULL,
 description VARCHAR(1000) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '待受理',
 applicant_id BIGINT UNSIGNED NOT NULL,
 assignee_id BIGINT UNSIGNED NULL,
 return_id BIGINT NULL,
 resolution VARCHAR(1000) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 closed_at DATETIME NULL,
 INDEX(assignee_id,status), INDEX(order_id),
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id),
 FOREIGN KEY(applicant_id) REFERENCES sys_employee(id),
 FOREIGN KEY(assignee_id) REFERENCES sys_employee(id),
 FOREIGN KEY(return_id) REFERENCES crm_order_return(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS crm_after_sales_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 ticket_id BIGINT UNSIGNED NOT NULL,
 action VARCHAR(30) NOT NULL,
 note VARCHAR(1000) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(ticket_id) REFERENCES crm_after_sales_ticket(id),
 FOREIGN KEY(operator_id) REFERENCES sys_employee(id)
) ENGINE=InnoDB;
-- OWNER nodes are configurable. Existing rules and pending snapshots remain unchanged.
