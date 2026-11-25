USE crm;
SET NAMES utf8mb4;
UPDATE sys_permission SET name='订单审批' WHERE code='approval:list';
INSERT INTO sys_permission(parent_id,name,code,type,sort_order,status)
SELECT p.id,'合同审批','approval:contract',2,1,1 FROM sys_permission p
WHERE p.code='approval' AND NOT EXISTS(SELECT 1 FROM sys_permission q WHERE q.code='approval:contract');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT DISTINCT rp.role_id,new_page.id FROM sys_role_permission rp
JOIN sys_permission old_page ON old_page.id=rp.permission_id AND old_page.code IN('approval','approval:list')
CROSS JOIN sys_permission new_page WHERE new_page.code='approval:contract';
