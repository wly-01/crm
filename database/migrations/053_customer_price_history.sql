USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_customer_price_history (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 order_id BIGINT NOT NULL,source_log_id BIGINT NOT NULL,line_no INT NOT NULL,
 customer_id BIGINT UNSIGNED NOT NULL,product_id BIGINT UNSIGNED NOT NULL,
 product_name VARCHAR(200) NOT NULL,unit VARCHAR(50),bundle_name VARCHAR(100),
 quantity INT NOT NULL,original_price DECIMAL(14,2) NOT NULL,deal_price DECIMAL(14,4) NOT NULL,
 payable_amount DECIMAL(14,2) NOT NULL,recorded_at DATETIME NOT NULL,
 UNIQUE KEY uk_price_source(source_log_id,line_no),INDEX(customer_id,product_id,recorded_at),
 FOREIGN KEY(order_id) REFERENCES crm_sales_order(id),FOREIGN KEY(source_log_id) REFERENCES crm_order_price_log(id)
) ENGINE=InnoDB COMMENT='确认及后续改价的客户商品成交快照';
INSERT IGNORE INTO crm_customer_price_history(order_id,source_log_id,line_no,customer_id,product_id,product_name,unit,bundle_name,quantity,original_price,deal_price,payable_amount,recorded_at)
SELECT o.id,l.id,j.line_no,o.customer_id,j.product_id,j.product_name,j.unit,j.bundle_name,j.quantity,j.original_price,j.deal_price,j.payable_amount,l.created_at
FROM crm_sales_order o JOIN crm_order_price_log l ON l.order_id=o.id
JOIN JSON_TABLE(l.snapshot,'$.items[*]' COLUMNS(line_no FOR ORDINALITY,product_id BIGINT PATH '$.productId',product_name VARCHAR(200) PATH '$.productName',unit VARCHAR(50) PATH '$.unit',bundle_name VARCHAR(100) PATH '$.bundleName',quantity INT PATH '$.quantity',original_price DECIMAL(14,2) PATH '$.originalPrice',deal_price DECIMAL(14,4) PATH '$.dealPrice',payable_amount DECIMAL(14,2) PATH '$.payableAmount')) j
WHERE o.confirmed_at IS NOT NULL AND l.id>=COALESCE((SELECT MIN(v.id) FROM crm_order_price_log v WHERE v.order_id=o.id AND v.reason='确认订单，占用库存并锁定价格'),(SELECT MAX(v.id) FROM crm_order_price_log v WHERE v.order_id=o.id)) AND j.quantity>0;
