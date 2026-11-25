USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_quotation (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,quotation_no VARCHAR(64) NOT NULL UNIQUE,
 customer_id BIGINT UNSIGNED NOT NULL,customer_name VARCHAR(200) NOT NULL,owner_id BIGINT UNSIGNED NOT NULL,
 name VARCHAR(200) NOT NULL,quotation_date DATE NOT NULL,valid_until DATE NOT NULL,
 status VARCHAR(30) NOT NULL DEFAULT '草稿',revision INT NOT NULL DEFAULT 1,
 request_json JSON NOT NULL,price_snapshot JSON NOT NULL,amount DECIMAL(14,2) NOT NULL,
 special_reason VARCHAR(500),remark VARCHAR(1000),steps JSON NULL,rule_snapshot JSON NULL,
 applicant_id BIGINT UNSIGNED NULL,current_step INT NOT NULL DEFAULT 1,
 order_id BIGINT NULL UNIQUE,accepted_at DATETIME NULL,customer_note VARCHAR(500) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(customer_id) REFERENCES crm_customer(id),FOREIGN KEY(owner_id) REFERENCES sys_employee(id),FOREIGN KEY(order_id) REFERENCES crm_sales_order(id),INDEX(owner_id,status)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS crm_quotation_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,quotation_id BIGINT UNSIGNED NOT NULL,
 revision INT NOT NULL,action VARCHAR(50) NOT NULL,note VARCHAR(1000) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL,snapshot JSON NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(quotation_id) REFERENCES crm_quotation(id),FOREIGN KEY(operator_id) REFERENCES sys_employee(id)
) ENGINE=InnoDB;
INSERT IGNORE INTO crm_approval_rule(business_type,stages) VALUES('QUOTATION',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','DIRECTOR','minAmount',100000)));
INSERT IGNORE INTO sys_permission(parent_id,name,code,type,sort_order,status)
SELECT id,'报价单','order:quotations',2,0,1 FROM sys_permission WHERE code='order';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r JOIN sys_permission p ON p.code='order:quotations'
WHERE r.code IN ('ROLE_ADMIN','ROLE_SALESPERSON','ROLE_SALES','ROLE_SALES_MANAGER','ROLE_SALES_DIRECTOR','ROLE_ORDER_SPECIALIST','ROLE_OPERATOR','ROLE_ENTERPRISE_OWNER');
