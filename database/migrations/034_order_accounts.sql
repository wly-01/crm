USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_sales_order ADD payment_due_date DATE NULL COMMENT '约定收款期限';
ALTER TABLE crm_order_refund ADD credit_amount DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '退货冲减未收货款；amount为实际退款';
CREATE TABLE crm_order_receipt (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,order_id BIGINT NOT NULL,request_key VARCHAR(64) NOT NULL UNIQUE,
 amount DECIMAL(14,2) NOT NULL,received_date DATE NOT NULL,method VARCHAR(30) NOT NULL,
 reference_no VARCHAR(100) NOT NULL,reason VARCHAR(500) NOT NULL,status VARCHAR(10) NOT NULL DEFAULT '有效',
 legacy_payment_id BIGINT UNSIGNED NULL,
 active_reference_no VARCHAR(100) GENERATED ALWAYS AS (CASE WHEN status='有效' THEN reference_no ELSE NULL END) STORED,
 active_legacy_id BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status='有效' THEN legacy_payment_id ELSE NULL END) STORED,
 operator_id BIGINT UNSIGNED NOT NULL,operator_name VARCHAR(100) NOT NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 void_reason VARCHAR(500) NULL,void_by VARCHAR(100) NULL,void_at DATETIME NULL,
 UNIQUE KEY uk_active_reference(active_reference_no),UNIQUE KEY uk_active_legacy(active_legacy_id),INDEX idx_receipt_order(order_id),
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id),FOREIGN KEY(legacy_payment_id) REFERENCES crm_payment(id)
) COMMENT='订单逐笔回款凭证，作废保留轨迹';
CREATE TABLE crm_order_account_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,order_id BIGINT NOT NULL,action VARCHAR(30) NOT NULL,reason VARCHAR(500) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL,operator_name VARCHAR(100) NOT NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id)
) COMMENT='收款登记作废及账期变更记录';
CREATE VIEW crm_order_financial AS
 SELECT b.*,b.payable_amount-b.returned_amount net_amount,
 b.received_amount-b.refunded_amount net_received,
 GREATEST(b.payable_amount-b.returned_amount-b.received_amount+b.refunded_amount,0) outstanding_amount,
 GREATEST(b.received_amount-b.refunded_amount-b.payable_amount+b.returned_amount,0) overpaid_amount
 FROM (SELECT o.*,
 COALESCE((SELECT SUM(r.refund_amount) FROM crm_order_return r WHERE r.order_id=o.id AND r.status IN('待退款','已完成')),0) returned_amount,
 COALESCE((SELECT SUM(r.amount) FROM crm_order_receipt r WHERE r.order_id=o.id AND r.status='有效'),0) received_amount,
 COALESCE((SELECT SUM(r.credit_amount) FROM crm_order_refund r WHERE r.order_id=o.id),0) credited_amount
 FROM crm_sales_order o) b;
