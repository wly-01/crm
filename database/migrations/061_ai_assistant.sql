USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_ai_session (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 employee_id BIGINT UNSIGNED NOT NULL,
 title VARCHAR(100) NOT NULL DEFAULT '新会话',
 archived TINYINT NOT NULL DEFAULT 0,
 busy TINYINT NOT NULL DEFAULT 0,
 run_key VARCHAR(64) NULL,
 summary JSON NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 KEY idx_ai_owner(employee_id,archived,updated_at),
 CONSTRAINT fk_ai_employee FOREIGN KEY(employee_id) REFERENCES sys_employee(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS crm_ai_turn (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 session_id BIGINT UNSIGNED NOT NULL,
 request_key VARCHAR(64) NOT NULL,
 input_mode VARCHAR(16) NOT NULL,
 user_text TEXT NOT NULL,
 answer MEDIUMTEXT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'running',
 error_message VARCHAR(500) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uk_ai_request(session_id,request_key),
 CONSTRAINT fk_ai_turn_session FOREIGN KEY(session_id) REFERENCES crm_ai_session(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS crm_ai_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 turn_id BIGINT UNSIGNED NOT NULL,
 payload JSON NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 KEY idx_ai_event_turn(turn_id,id),
 CONSTRAINT fk_ai_event_turn FOREIGN KEY(turn_id) REFERENCES crm_ai_turn(id)
) ENGINE=InnoDB;
INSERT INTO sys_permission(parent_id,name,code,type,sort_order,status)
SELECT NULL,'AI助手','assistant',1,1,1
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE code='assistant');
INSERT IGNORE INTO sys_role_permission(role_id,permission_id)
SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.status=1 AND p.code='assistant';
