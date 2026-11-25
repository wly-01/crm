USE crm;
SET NAMES utf8mb4;
-- New input still selects exactly one target. Converted records retain lead_id as provenance.
ALTER TABLE crm_follow MODIFY lead_id BIGINT UNSIGNED NULL COMMENT '来源线索；转为客户后保留，customer_id关联转化客户';
START TRANSACTION;
CREATE TEMPORARY TABLE inherited_follow_repair AS
SELECT f.id,l.converted_customer_id customer_id,c.name customer_name,l.converted_at
FROM crm_follow f JOIN crm_lead l ON l.id=f.lead_id
JOIN crm_customer c ON c.id=l.converted_customer_id
WHERE l.status='已转化' AND f.customer_id IS NULL;
UPDATE crm_follow f JOIN inherited_follow_repair r ON r.id=f.id
SET f.customer_id=r.customer_id,f.customer_name=r.customer_name;
-- Restore only plans identifiable as cancelled by the old conversion operation.
UPDATE crm_follow_plan p JOIN inherited_follow_repair r ON r.id=p.follow_id
SET p.status='待跟进',p.completed_at=NULL
WHERE p.status='已取消' AND r.converted_at IS NOT NULL
AND p.completed_at BETWEEN r.converted_at-INTERVAL 1 SECOND AND r.converted_at+INTERVAL 1 SECOND;
UPDATE crm_customer c JOIN (SELECT f.customer_id,MAX(COALESCE(f.follow_time,f.created_at)) last_time
 FROM crm_follow f WHERE f.customer_id IN (SELECT customer_id FROM inherited_follow_repair)
 AND (f.method IS NULL OR f.method<>'提醒调整') GROUP BY f.customer_id) x ON x.customer_id=c.id
SET c.last_follow_time=x.last_time,c.updated_at=c.updated_at;
DROP TEMPORARY TABLE inherited_follow_repair;
COMMIT;
