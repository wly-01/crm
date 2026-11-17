USE crm;
ALTER TABLE sys_user ADD COLUMN employee_id BIGINT UNSIGNED NULL,
 ADD UNIQUE KEY uk_user_employee(employee_id),
 ADD CONSTRAINT fk_user_employee FOREIGN KEY(employee_id) REFERENCES sys_employee(id) ON DELETE SET NULL;
