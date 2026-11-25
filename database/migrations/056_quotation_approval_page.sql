USE crm;
SET NAMES utf8mb4;
INSERT INTO sys_permission(parent_id,name,code,type,sort_order,status)
SELECT p.id,'报价审批','approval:quotation',2,2,1 FROM sys_permission p
WHERE p.code='approval' AND NOT EXISTS(SELECT 1 FROM sys_permission WHERE code='approval:quotation');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT DISTINCT rp.role_id,n.id FROM sys_role_permission rp
JOIN sys_permission p ON p.id=rp.permission_id AND p.code IN('approval','approval:list','order:quotations')
CROSS JOIN sys_permission n WHERE n.code='approval:quotation';
