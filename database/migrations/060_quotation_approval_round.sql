USE crm;
SET NAMES utf8mb4;
SET @ddl=IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='crm_quotation' AND column_name='approval_round')=0,'ALTER TABLE crm_quotation ADD COLUMN approval_round INT NOT NULL DEFAULT 0','SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- Recover known submitted rounds from existing events, never invent approval outcomes.
UPDATE crm_quotation q SET approval_round=GREATEST(approval_round,(SELECT COUNT(*) FROM crm_quotation_event e WHERE e.quotation_id=q.id AND e.action='提交审批'),CASE WHEN q.status IN ('待审批','已批准','客户已接受','客户已拒绝','已转订单','已驳回') THEN 1 ELSE 0 END);
