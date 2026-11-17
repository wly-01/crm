-- =====================================================================
-- 权限管理增强：菜单元数据 + 主题样式配置
-- 1. sys_permission 表新增 icon 字段（菜单图标）
-- 2. 新增 sys_theme_config 表（主题样式配置，单行）
-- =====================================================================
USE crm;
START TRANSACTION;

-- 1. sys_permission 新增 icon 字段（若不存在）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'crm' AND TABLE_NAME = 'sys_permission' AND COLUMN_NAME = 'icon'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE sys_permission ADD COLUMN icon VARCHAR(64) NULL COMMENT ''菜单图标(Element Plus 图标名)'' AFTER code',
  'SELECT ''icon column already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 新增主题样式配置表（单行配置）
CREATE TABLE IF NOT EXISTS sys_theme_config (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  primary_color VARCHAR(32) NOT NULL DEFAULT '#409eff' COMMENT '主题主色',
  sidebar_bg VARCHAR(32) NOT NULL DEFAULT '#0d1b2a' COMMENT '侧边栏背景色',
  sidebar_text VARCHAR(32) NOT NULL DEFAULT '#8ba3c0' COMMENT '侧边栏文字色',
  logo_text VARCHAR(100) NOT NULL DEFAULT '慕安 CRM' COMMENT '系统名称/Logo文字',
  font_size VARCHAR(16) NOT NULL DEFAULT '14' COMMENT '全局字号(px)',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB COMMENT='主题样式配置';

-- 初始化一行默认配置
INSERT INTO sys_theme_config(id, primary_color, sidebar_bg, sidebar_text, logo_text, font_size)
SELECT 1, '#409eff', '#0d1b2a', '#8ba3c0', '慕安 CRM', '14'
WHERE NOT EXISTS (SELECT 1 FROM sys_theme_config WHERE id = 1);

COMMIT;
