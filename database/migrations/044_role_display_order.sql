CREATE TABLE IF NOT EXISTS sys_role_display_order (
 role_id BIGINT PRIMARY KEY,
 sort_order INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT IGNORE INTO sys_role_display_order(role_id,sort_order) SELECT id,id FROM sys_role;
