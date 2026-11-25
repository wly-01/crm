USE crm;
SET NAMES utf8mb4;

-- Historical business dates use the persisted creation date, never today's date.
-- sign_date on pending contracts is a default business date, not proof of signing.
-- Pending approvals affected by contract changes must be submitted again.
CREATE TEMPORARY TABLE repair_contract_dates (
  id BIGINT UNSIGNED PRIMARY KEY
) ENGINE=InnoDB;
START TRANSACTION;
INSERT INTO repair_contract_dates
SELECT c.id FROM crm_contract c LEFT JOIN sys_employee e ON e.id=c.owner_id
WHERE ((c.sign_date IS NULL OR TRIM(c.sign_date)='')
       AND c.status='待签署' AND c.created_at IS NOT NULL)
   OR (e.id IS NOT NULL AND NOT(c.owner_name <=> e.name));

UPDATE crm_contract_approval a JOIN repair_contract_dates r ON r.id=a.contract_id
SET a.status='已失效' WHERE a.status='审批中';
UPDATE crm_contract_approval_state s JOIN repair_contract_dates r ON r.id=s.contract_id
SET s.status='未提交',s.approved_fingerprint=NULL;
UPDATE crm_contract c JOIN repair_contract_dates r ON r.id=c.id
LEFT JOIN sys_employee e ON e.id=c.owner_id
SET c.sign_date=CASE WHEN (c.sign_date IS NULL OR TRIM(c.sign_date)='')
                          AND c.status='待签署'
                    THEN DATE_FORMAT(c.created_at,'%Y-%m-%d') ELSE c.sign_date END,
    c.owner_name=CASE WHEN e.id IS NOT NULL THEN e.name ELSE c.owner_name END,
    c.status=CASE WHEN c.status='执行中' AND EXISTS
      (SELECT 1 FROM crm_contract_approval_state s WHERE s.contract_id=c.id)
      THEN '待签署' ELSE c.status END;

UPDATE crm_sales_order
SET request_json=JSON_SET(request_json,'$.orderDate',DATE_FORMAT(created_at,'%Y-%m-%d')),
    updated_at=updated_at
WHERE JSON_TYPE(request_json)='OBJECT' AND created_at IS NOT NULL
  AND (JSON_EXTRACT(request_json,'$.orderDate') IS NULL
       OR JSON_TYPE(JSON_EXTRACT(request_json,'$.orderDate'))='NULL'
       OR JSON_UNQUOTE(JSON_EXTRACT(request_json,'$.orderDate'))='');
COMMIT;
DROP TEMPORARY TABLE repair_contract_dates;
