USE crm;
SET NAMES utf8mb4;
SET @ai_customer_column=(SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='crm_ai_session' AND COLUMN_NAME='customer_id');
SET @ai_customer_sql=IF(@ai_customer_column=0,'ALTER TABLE crm_ai_session ADD COLUMN customer_id BIGINT UNSIGNED NULL, ADD INDEX idx_ai_customer(customer_id)','SELECT 1');
PREPARE ai_customer_stmt FROM @ai_customer_sql;
EXECUTE ai_customer_stmt;
DEALLOCATE PREPARE ai_customer_stmt;
