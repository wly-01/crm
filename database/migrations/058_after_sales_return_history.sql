USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_after_sales_return (
 ticket_id BIGINT UNSIGNED NOT NULL,
 return_id BIGINT NOT NULL,
 PRIMARY KEY(ticket_id,return_id),
 UNIQUE KEY uk_after_sales_return(return_id),
 FOREIGN KEY(ticket_id) REFERENCES crm_after_sales_ticket(id),
 FOREIGN KEY(return_id) REFERENCES crm_order_return(id)
) COMMENT='售后工单历次退货申请关联，驳回后重提保留历史';
INSERT IGNORE INTO crm_after_sales_return(ticket_id,return_id)
SELECT t.id,r.id FROM crm_after_sales_ticket t JOIN crm_order_return r ON r.id=t.return_id AND r.order_id=t.order_id;
