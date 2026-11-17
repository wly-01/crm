USE crm;
-- Backfill only an exact, unique employee-name match for historical assigned leads.
UPDATE crm_lead l JOIN
 (SELECT name,MIN(id) AS id FROM sys_employee GROUP BY name HAVING COUNT(*)=1) e
 ON e.name=l.owner_name SET l.owner_id=e.id WHERE l.owner_id IS NULL AND l.in_pool=0;
