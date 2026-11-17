USE crm;
START TRANSACTION;
UPDATE crm_lead l JOIN sys_employee e ON e.id=l.owner_id
SET l.owner_id=NULL,l.owner_name=NULL,l.in_pool=1,l.enter_pool_time=NOW(),l.pool_reason='销售离职释放，急需尽快分配'
WHERE (e.status<>1 OR e.employment_status<>1) AND l.in_pool=0 AND l.status<>'已转化';
SELECT ROW_COUNT() AS released_leads;
COMMIT;
