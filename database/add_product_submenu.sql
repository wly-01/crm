-- =====================================================================
-- 产品模块改造：产品 → 带子目录的一级菜单（产品档案/产品分类/产品单位/产品价格）
-- 新增产品分类、产品单位两张表；新增 4 个子权限并给有产品权限的角色分配
-- 脚本幂等，可重复执行
-- =====================================================================
USE crm;
START TRANSACTION;

-- ---------------------------------------------------------------------
-- 第一步：产品分类表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS crm_product_category (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL COMMENT '分类名称',
  code VARCHAR(64) NULL COMMENT '分类编码',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  `status` VARCHAR(20) NOT NULL DEFAULT '启用' COMMENT '启用/停用',
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_category_name (name)
) ENGINE=InnoDB COMMENT='产品分类';

-- ---------------------------------------------------------------------
-- 第二步：产品单位表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS crm_product_unit (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL COMMENT '单位名称',
  code VARCHAR(64) NULL COMMENT '单位编码',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  `status` VARCHAR(20) NOT NULL DEFAULT '启用' COMMENT '启用/停用',
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_unit_name (name)
) ENGINE=InnoDB COMMENT='产品单位';

-- ---------------------------------------------------------------------
-- 第三步：初始化默认分类与单位（与前端原有硬编码保持一致）
-- ---------------------------------------------------------------------
INSERT INTO crm_product_category(name, code, sort_order, status)
SELECT v.name, v.code, v.sort_order, '启用'
FROM (
  SELECT '一次性拖鞋' AS name, 'SLIPPER' AS code, 0 AS sort_order UNION ALL
  SELECT '一次性牙刷', 'TOOTHBRUSH', 1 UNION ALL
  SELECT '床上用品', 'BEDDING', 2 UNION ALL
  SELECT '洗漱用品', 'TOILETRIES', 3 UNION ALL
  SELECT '毛巾浴巾', 'TOWEL', 4 UNION ALL
  SELECT '餐饮用品', 'CATERING', 5 UNION ALL
  SELECT '清洁用品', 'CLEANING', 6 UNION ALL
  SELECT '其他', 'OTHER', 7
) v
WHERE NOT EXISTS (SELECT 1 FROM crm_product_category WHERE name = v.name);

INSERT INTO crm_product_unit(name, code, sort_order, status)
SELECT v.name, v.code, v.sort_order, '启用'
FROM (
  SELECT '双' AS name, 'PAIR' AS code, 0 AS sort_order UNION ALL
  SELECT '支', 'PIECE', 1 UNION ALL
  SELECT '套', 'SET', 2 UNION ALL
  SELECT '条', 'STRIP', 3 UNION ALL
  SELECT '张', 'SHEET', 4 UNION ALL
  SELECT '包', 'PACK', 5 UNION ALL
  SELECT '箱', 'BOX', 6 UNION ALL
  SELECT '件', 'CASE', 7
) v
WHERE NOT EXISTS (SELECT 1 FROM crm_product_unit WHERE name = v.name);

-- ---------------------------------------------------------------------
-- 第四步：清理旧的产品子权限，改为 4 个子权限
--   product:archive 产品档案 / product:category 产品分类
--   product:unit 产品单位 / product:price 产品价格
-- ---------------------------------------------------------------------
-- 删除旧的 product:list（若存在且无角色引用时安全删除；这里先保留数据完整性，改为直接改名复用）
UPDATE sys_permission SET name = '产品档案', code = 'product:archive'
WHERE code = 'product:list'
  AND NOT EXISTS (SELECT 1 FROM (SELECT 1 AS x FROM sys_permission WHERE code = 'product:archive') t);

-- 确保 product 一级权限存在
INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT NULL, '产品', 'product', 1, 4
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product');

-- 新增三个子权限：分类、单位、价格
INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT (SELECT id FROM sys_permission WHERE code = 'product'), '产品分类', 'product:category', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product:category');

INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT (SELECT id FROM sys_permission WHERE code = 'product'), '产品单位', 'product:unit', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product:unit');

INSERT INTO sys_permission(parent_id, name, code, type, sort_order)
SELECT (SELECT id FROM sys_permission WHERE code = 'product'), '产品价格', 'product:price', 2, 3
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'product:price');

-- 产品档案放在第一个
UPDATE sys_permission SET sort_order = 0 WHERE code = 'product:archive';

-- ---------------------------------------------------------------------
-- 第五步：给所有已有"产品"权限的角色，自动补上新的子权限
-- ---------------------------------------------------------------------
INSERT INTO sys_role_permission(role_id, permission_id)
SELECT DISTINCT rp.role_id, p.id
FROM sys_role_permission rp
JOIN sys_permission parent ON parent.id = rp.permission_id AND parent.code = 'product'
JOIN sys_permission p ON p.parent_id = parent.id
WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission x WHERE x.role_id = rp.role_id AND x.permission_id = p.id);

COMMIT;

-- ---------------------------------------------------------------------
-- 验证
-- ---------------------------------------------------------------------
SELECT id, parent_id, name, code, sort_order FROM sys_permission WHERE code LIKE 'product%' ORDER BY sort_order, id;
SELECT name FROM crm_product_category ORDER BY sort_order;
SELECT name FROM crm_product_unit ORDER BY sort_order;
