-- =====================================================================
-- 新增角色：商品管理员、销售人员、运营人员，并分配产品等模块权限
-- 适配工贸一体酒店/民宿一次性用品业务
-- 脚本幂等，可重复执行（使用 WHERE NOT EXISTS 防重复）
-- =====================================================================
USE crm;
START TRANSACTION;

-- ---------------------------------------------------------------------
-- 第一步：新增"产品"一级权限（若上一轮 add_product_permission.sql 未执行）
-- ---------------------------------------------------------------------
INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT NULL, '产品', 'product', 1, 4
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product');

INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT (SELECT id FROM sys_permission WHERE code = 'product'), '产品管理', 'product:list', 2, 0
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product:list');

-- ---------------------------------------------------------------------
-- 第二步：新增三个角色（若不存在）
-- ---------------------------------------------------------------------
INSERT INTO sys_role(name, code, description, status)
SELECT '商品管理员', 'ROLE_PRODUCT_ADMIN', '负责产品添加、修改、删除，管理产品与订单', 1
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'ROLE_PRODUCT_ADMIN');

INSERT INTO sys_role(name, code, description, status)
SELECT '销售人员', 'ROLE_SALESPERSON', '查看产品，跟进分配给自己的线索与客户、商机', 1
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'ROLE_SALESPERSON');

INSERT INTO sys_role(name, code, description, status)
SELECT '运营人员', 'ROLE_OPERATOR', '负责线索的添加与分配、客户管理', 1
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'ROLE_OPERATOR');

-- ---------------------------------------------------------------------
-- 第三步：给角色分配模块权限
--   grantModulePermissions(roleCode, [一级模块code...])：授予该模块下所有子权限
--   模块列表（与后端 AuthService.ALL_PERMISSIONS 及前端路由 meta.permission 对应）：
--     dashboard 工作台 / todo 待办 / clue 线索 / customer 客户 /
--     opportunity 商机 / product 产品 / order 订单 / data 数据 / target 业务目标
-- ---------------------------------------------------------------------

-- 商品管理员：产品 + 订单 + 线索 + 客户 + 商机 + 工作台 + 待办 + 业务目标
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN (SELECT 'dashboard' AS module_code UNION ALL SELECT 'todo' UNION ALL SELECT 'target'
      UNION ALL SELECT 'clue' UNION ALL SELECT 'customer' UNION ALL SELECT 'opportunity'
      UNION ALL SELECT 'product' UNION ALL SELECT 'order') m
JOIN sys_permission p ON (p.code = m.module_code OR p.code LIKE CONCAT(m.module_code, ':%'))
WHERE r.code = 'ROLE_PRODUCT_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission x WHERE x.role_id = r.id AND x.permission_id = p.id);

-- 销售人员：产品 + 线索 + 客户 + 商机 + 工作台 + 待办 + 业务目标
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN (SELECT 'dashboard' AS module_code UNION ALL SELECT 'todo' UNION ALL SELECT 'target'
      UNION ALL SELECT 'clue' UNION ALL SELECT 'customer' UNION ALL SELECT 'opportunity'
      UNION ALL SELECT 'product') m
JOIN sys_permission p ON (p.code = m.module_code OR p.code LIKE CONCAT(m.module_code, ':%'))
WHERE r.code = 'ROLE_SALESPERSON'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission x WHERE x.role_id = r.id AND x.permission_id = p.id);

-- 运营人员：线索 + 客户 + 工作台 + 待办 + 业务目标
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN (SELECT 'dashboard' AS module_code UNION ALL SELECT 'todo' UNION ALL SELECT 'target'
      UNION ALL SELECT 'clue' UNION ALL SELECT 'customer') m
JOIN sys_permission p ON (p.code = m.module_code OR p.code LIKE CONCAT(m.module_code, ':%'))
WHERE r.code = 'ROLE_OPERATOR'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission x WHERE x.role_id = r.id AND x.permission_id = p.id);

COMMIT;

-- ---------------------------------------------------------------------
-- 验证：查看新增角色及其权限
-- ---------------------------------------------------------------------
SELECT r.id, r.name, r.code
FROM sys_role r
WHERE r.code IN ('ROLE_PRODUCT_ADMIN', 'ROLE_SALESPERSON', 'ROLE_OPERATOR')
ORDER BY r.id;

SELECT r.name AS 角色, p.code AS 权限code
FROM sys_role r
JOIN sys_role_permission rp ON rp.role_id = r.id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.code IN ('ROLE_PRODUCT_ADMIN', 'ROLE_SALESPERSON', 'ROLE_OPERATOR')
ORDER BY r.id, p.code;
