USE crm;
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO sys_role(name,code,description,status)
SELECT '销售总监','ROLE_SALES_DIRECTOR','管理各销售部门的客户、订单和业务目标，负责大额业务二级审批；不授予系统设置、财务执行或库存调整权限',1
WHERE NOT EXISTS(SELECT 1 FROM sys_role WHERE code='ROLE_SALES_DIRECTOR');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.code='ROLE_SALES_DIRECTOR' AND p.code IN (
 'dashboard','dashboard:overview','todo','target',
 'clue','clue:lead','clue:pool','customer','customer:list','customer:sea','customer:contact','customer:follow',
 'order','order:sales','order:contract','order:payment','order:pricing',
 'approval','approval:list','data','data:customer','data:funnel','data:follow','data:payment',
 'product','product:archive','product:category','product:unit','product:inventory');
-- 仅替换上一版默认规则的第二级；保留自定义规则及在途申请的快照和节点。
INSERT INTO crm_approval_setting_event(category,reference_no,reason,before_json,after_json,operator_id,operator_name)
SELECT '规则配置',business_type,'新增销售总监，将默认大额业务第二级审批交由销售总监',
 JSON_OBJECT('revision',revision,'stages',stages),
 JSON_OBJECT('revision',revision+1,'stages',JSON_SET(stages,'$[1].role','DIRECTOR')),0,'系统升级'
FROM crm_approval_rule WHERE revision=1 AND JSON_LENGTH(stages)=2
 AND JSON_UNQUOTE(JSON_EXTRACT(stages,'$[1].role'))='ADMIN'
 AND business_type IN ('ORDER_PRICE','PRICE_CHANGE','RETURN','REFUND');
UPDATE crm_approval_rule SET stages=JSON_SET(stages,'$[1].role','DIRECTOR'),revision=revision+1,updated_by=NULL
WHERE revision=1 AND JSON_LENGTH(stages)=2 AND JSON_UNQUOTE(JSON_EXTRACT(stages,'$[1].role'))='ADMIN'
 AND business_type IN ('ORDER_PRICE','PRICE_CHANGE','RETURN','REFUND');
COMMIT;
