USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_customer ADD COLUMN vip TINYINT NOT NULL DEFAULT 0 COMMENT 'VIP客户';
CREATE TABLE crm_promotion (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL,
 type VARCHAR(20) NOT NULL, audience VARCHAR(20) NOT NULL DEFAULT 'ALL',
 customer_ids JSON NOT NULL, product_ids JSON NOT NULL, categories JSON NOT NULL,
 rate DECIMAL(8,4), threshold_amount DECIMAL(14,2), reduction DECIMAL(14,2), special_price DECIMAL(14,2),
 starts_at DATETIME NULL, ends_at DATETIME NULL, stackable BOOLEAN NOT NULL DEFAULT FALSE,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='优惠策略：折扣、满减、客户专享价';
CREATE TABLE crm_bundle (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL, price DECIMAL(14,2) NOT NULL,
 items JSON NOT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='固定套餐及产品数量';
CREATE TABLE crm_sales_order (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(64) NOT NULL UNIQUE,
 customer_id BIGINT UNSIGNED NOT NULL, customer_name VARCHAR(100) NOT NULL, owner_id BIGINT UNSIGNED NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '草稿', original_amount DECIMAL(14,2) NOT NULL,
 discount_amount DECIMAL(14,2) NOT NULL, payable_amount DECIMAL(14,2) NOT NULL,
 request_json JSON NOT NULL, discounts JSON NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX(customer_id), INDEX(owner_id)
) COMMENT='销售订单及优惠规则快照';
CREATE TABLE crm_order_item (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, product_id BIGINT UNSIGNED NOT NULL,
 product_name VARCHAR(200) NOT NULL, unit VARCHAR(50), quantity INT NOT NULL,
 original_price DECIMAL(14,2) NOT NULL, deal_price DECIMAL(14,4) NOT NULL,
 original_amount DECIMAL(14,2) NOT NULL, payable_amount DECIMAL(14,2) NOT NULL,
 discount_amount DECIMAL(14,2) NOT NULL, bundle_name VARCHAR(100),
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id), INDEX(product_id)
) COMMENT='订单商品价格快照，订单优惠按比例分摊';
CREATE TABLE crm_order_price_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL,
 before_amount DECIMAL(14,2), after_amount DECIMAL(14,2) NOT NULL,
 reason VARCHAR(500) NOT NULL, operator_id BIGINT UNSIGNED NOT NULL, operator_name VARCHAR(100) NOT NULL,
 snapshot JSON NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id)
) COMMENT='订单完整计价及改价历史';
INSERT INTO sys_permission(parent_id,name,code,icon,type,sort_order,status)
SELECT id,'销售订单','order:sales','Document',2,3,1 FROM sys_permission WHERE code='order';
INSERT INTO sys_permission(parent_id,name,code,icon,type,sort_order,status)
SELECT id,'优惠与套餐','order:pricing','Document',2,4,1 FROM sys_permission WHERE code='order';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.code IN ('ROLE_ADMIN','ROLE_SALESPERSON','ROLE_SALES_MANAGER','ROLE_ORDER_SPECIALIST','ROLE_OPERATOR','ROLE_FINANCE')
AND p.code IN ('order','order:sales','order:pricing');
