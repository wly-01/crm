-- 新增"产品"一级权限，适配工贸一体酒店/民宿用品业务
-- 产品从"订单"下独立为一级模块，需要新增 product 权限 key
-- 执行前需已存在 sys_permission 表和相关角色
USE crm;
START TRANSACTION;

-- 1. 新增"产品"一级权限（type=1 分组/菜单）
INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT NULL, '产品', 'product', 1, 4
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product');

-- 2. 新增"产品管理"二级权限（type=2 页面）
INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT (SELECT id FROM sys_permission WHERE code = 'product'), '产品管理', 'product:list', 2, 0
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product:list');

-- 3. 给原本拥有"订单(order)"权限的角色，也分配"产品(product)"权限
--    这样产品管理员、销售人员（原本能看到订单）也能看到独立的产品菜单
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT rp.role_id, p.id
FROM sys_role_permission rp
JOIN sys_permission op ON op.id = rp.permission_id AND op.code = 'order'
JOIN sys_permission p ON p.code = 'product'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_role_permission x
  WHERE x.role_id = rp.role_id AND x.permission_id = p.id
);

-- 同时把 product:list 也分配给这些角色
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT rp.role_id, p.id
FROM sys_role_permission rp
JOIN sys_permission op ON op.id = rp.permission_id AND op.code = 'order'
JOIN sys_permission p ON p.code = 'product:list'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_role_permission x
  WHERE x.role_id = rp.role_id AND x.permission_id = p.id
);

COMMIT;

-- 验证
SELECT p.id, p.code, p.name, p.type
FROM sys_permission p
WHERE p.code IN ('product', 'product:list');
