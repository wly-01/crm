USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_customer ADD credit_enabled TINYINT NOT NULL DEFAULT 0,
 ADD credit_limit DECIMAL(14,2) NOT NULL DEFAULT 0,
 ADD payment_mode VARCHAR(20) NOT NULL DEFAULT 'PREPAID',
 ADD payment_days INT NOT NULL DEFAULT 0,
 ADD payment_anchor VARCHAR(20) NOT NULL DEFAULT 'CONFIRM',
 ADD credit_revision INT NOT NULL DEFAULT 0;
ALTER TABLE crm_sales_order ADD payment_terms_json JSON NULL;
ALTER TABLE crm_approval ADD credit_fingerprint VARCHAR(64) NULL;
CREATE TABLE crm_customer_credit_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 customer_id BIGINT UNSIGNED NOT NULL,
 before_json JSON NOT NULL,after_json JSON NOT NULL,
 reason VARCHAR(500) NOT NULL,operator_id BIGINT UNSIGNED NOT NULL,
 operator_name VARCHAR(100) NULL,created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_credit_customer(customer_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户授信与账期配置变更记录';
INSERT INTO crm_approval_rule(business_type,stages)
VALUES('CREDIT',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','DIRECTOR','minAmount',0)));
-- 更新视图以暴露新订单账期快照；不修改原订单应收或历史约定日期。
CREATE OR REPLACE VIEW crm_order_financial AS
 SELECT b.*,b.payable_amount-b.returned_amount net_amount,
 b.received_amount-b.refunded_amount net_received,
 GREATEST(b.payable_amount-b.returned_amount-b.received_amount+b.refunded_amount,0) outstanding_amount,
 GREATEST(b.received_amount-b.refunded_amount-b.payable_amount+b.returned_amount,0) overpaid_amount
 FROM (SELECT o.*,
 COALESCE((SELECT SUM(r.refund_amount) FROM crm_order_return r WHERE r.order_id=o.id AND r.status IN('待退款','已完成')),0) returned_amount,
 COALESCE((SELECT SUM(r.amount) FROM crm_order_receipt r WHERE r.order_id=o.id AND r.status='有效'),0) received_amount,
 COALESCE((SELECT SUM(r.credit_amount) FROM crm_order_refund r WHERE r.order_id=o.id),0) credited_amount
 FROM crm_sales_order o) b;
