USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_product ADD reserved_stock INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已确认未发货占用', ADD safety_stock INT UNSIGNED NOT NULL DEFAULT 50 COMMENT '可用库存预警线';
ALTER TABLE crm_sales_order ADD fulfillment_status VARCHAR(20) NOT NULL DEFAULT '未确认';
CREATE TABLE crm_order_reservation (
 order_id BIGINT NOT NULL, product_id BIGINT UNSIGNED NOT NULL, quantity INT NOT NULL, shipped_quantity INT NOT NULL DEFAULT 0,
 PRIMARY KEY(order_id,product_id), FOREIGN KEY(order_id) REFERENCES crm_sales_order(id)
) COMMENT='订单商品占用与累计发货数量';
CREATE TABLE crm_shipment (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, shipment_no VARCHAR(64) NOT NULL UNIQUE, request_key VARCHAR(64) NOT NULL UNIQUE,
 order_id BIGINT NOT NULL, carrier VARCHAR(100) NOT NULL, tracking_no VARCHAR(100) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '已发货', operator_id BIGINT UNSIGNED NOT NULL, operator_name VARCHAR(100) NOT NULL,
 shipped_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, received_at DATETIME NULL,
 received_by VARCHAR(100) NULL, remark VARCHAR(500) NOT NULL DEFAULT '',
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id)
) COMMENT='订单分批发货及物流签收记录';
CREATE TABLE crm_shipment_item (
 shipment_id BIGINT NOT NULL, product_id BIGINT UNSIGNED NOT NULL, product_name VARCHAR(200) NOT NULL, unit VARCHAR(50) NULL, quantity INT NOT NULL,
 PRIMARY KEY(shipment_id,product_id), FOREIGN KEY(shipment_id) REFERENCES crm_shipment(id)
) COMMENT='每批实际发货商品';
CREATE TABLE crm_inventory_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, product_id BIGINT UNSIGNED NOT NULL, product_name VARCHAR(200) NOT NULL,
 action VARCHAR(30) NOT NULL, stock_before INT NULL, stock_after INT NULL, reserved_before INT NOT NULL, reserved_after INT NOT NULL,
 order_id BIGINT NULL, shipment_id BIGINT NULL, reason VARCHAR(500) NOT NULL, operator_id BIGINT UNSIGNED NULL, operator_name VARCHAR(100) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_inventory_product(product_id,id), INDEX idx_inventory_order(order_id)
) COMMENT='库存及占用变化流水，保留产品名称快照';
START TRANSACTION;
-- 旧版本确认时已经扣减实物库存。升级仅恢复这部分实物并转为占用，不推定已发货。
INSERT INTO crm_order_reservation(order_id,product_id,quantity)
 SELECT i.order_id,i.product_id,SUM(i.quantity) FROM crm_order_item i JOIN crm_sales_order o ON o.id=i.order_id WHERE o.status='已确认' GROUP BY i.order_id,i.product_id;
UPDATE crm_product p JOIN (SELECT product_id,SUM(quantity) qty FROM crm_order_reservation GROUP BY product_id) r ON r.product_id=p.id SET p.stock=p.stock+r.qty,p.reserved_stock=r.qty;
UPDATE crm_sales_order SET fulfillment_status=CASE status WHEN '已确认' THEN '待发货' WHEN '已取消' THEN '已取消' ELSE '未确认' END;
INSERT INTO crm_inventory_log(product_id,product_name,action,stock_before,stock_after,reserved_before,reserved_after,reason)
 SELECT id,name,'期初登记',NULL,stock,0,reserved_stock,'库存管理升级期初；已确认未发货订单转为库存占用' FROM crm_product;
INSERT INTO sys_permission(parent_id,name,code,icon,type,sort_order,status) SELECT id,'库存管理','product:inventory','Box',2,3,1 FROM sys_permission WHERE code='product';
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE p.code='product:inventory' AND r.code IN('ROLE_ADMIN','ROLE_PRODUCT_ADMIN','ROLE_ORDER_SPECIALIST','ROLE_SALES_MANAGER','ROLE_SALESPERSON');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE r.code='ROLE_PRODUCT_ADMIN' AND p.code='order:sales';
COMMIT;
