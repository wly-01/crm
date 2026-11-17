USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_sales_order ADD refunded_amount DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '已登记实际退款合计';
CREATE TABLE crm_order_return (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, return_no VARCHAR(64) NOT NULL UNIQUE, request_key VARCHAR(64) NOT NULL UNIQUE,
 order_id BIGINT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT '待审核', reason VARCHAR(500) NOT NULL,
 refund_amount DECIMAL(14,2) NOT NULL, applicant_id BIGINT UNSIGNED NOT NULL, applicant_name VARCHAR(100) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id), INDEX idx_return_order(order_id,id)
) COMMENT='销售订单部分退货申请及退款核定金额';
CREATE TABLE crm_order_return_item (
 return_id BIGINT NOT NULL, product_id BIGINT UNSIGNED NOT NULL, product_name VARCHAR(200) NOT NULL, unit VARCHAR(50) NULL,
 quantity INT NOT NULL, good_quantity INT NULL, bad_quantity INT NULL,
 ordered_quantity INT NOT NULL, original_deal_amount DECIMAL(14,2) NOT NULL, refund_amount DECIMAL(14,2) NOT NULL,
 PRIMARY KEY(return_id,product_id), FOREIGN KEY(return_id) REFERENCES crm_order_return(id)
) COMMENT='退货商品、原成交金额快照及验收数量';
CREATE TABLE crm_order_return_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, return_id BIGINT NOT NULL, action VARCHAR(30) NOT NULL, reason VARCHAR(500) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL, operator_name VARCHAR(100) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(return_id) REFERENCES crm_order_return(id)
) COMMENT='申请审核验收退款的操作轨迹';
CREATE TABLE crm_order_refund (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, return_id BIGINT NOT NULL UNIQUE, order_id BIGINT NOT NULL,
 amount DECIMAL(14,2) NOT NULL, method VARCHAR(30) NOT NULL, reference_no VARCHAR(100) NOT NULL UNIQUE,
 reason VARCHAR(500) NOT NULL, operator_id BIGINT UNSIGNED NOT NULL, operator_name VARCHAR(100) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(return_id) REFERENCES crm_order_return(id), FOREIGN KEY(order_id) REFERENCES crm_sales_order(id)
) COMMENT='人工核实的实际退款凭证登记；不自动转账';
