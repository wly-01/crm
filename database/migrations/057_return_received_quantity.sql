USE crm;
SET NAMES utf8mb4;
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='crm_order_return_item' AND column_name='received_quantity')=0,'ALTER TABLE crm_order_return_item ADD COLUMN received_quantity INT NULL COMMENT ''累计实际收到数量'' AFTER quantity','SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
-- Existing completed inspections implied full receipt; preserve their original quantities.
UPDATE crm_order_return_item SET received_quantity=good_quantity+bad_quantity WHERE received_quantity IS NULL AND good_quantity IS NOT NULL AND bad_quantity IS NOT NULL;
ALTER TABLE crm_order_return_event MODIFY COLUMN reason TEXT NOT NULL;
