USE crm;
SET NAMES utf8mb4;
-- 补齐新增菜单的默认图标，保留用户自行设置的图标。
UPDATE sys_permission SET icon='Document'
WHERE code IN ('order:sales','order:pricing') AND (icon IS NULL OR TRIM(icon)='');
