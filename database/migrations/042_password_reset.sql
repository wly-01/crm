CREATE TABLE IF NOT EXISTS sys_password_reset_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 employee_id BIGINT NOT NULL,
 operator_id BIGINT NOT NULL,
 reason VARCHAR(500) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_password_reset_employee(employee_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
