USE crm;
ALTER TABLE sys_department ADD COLUMN manager_id BIGINT UNSIGNED NULL,
 ADD CONSTRAINT fk_department_manager FOREIGN KEY(manager_id) REFERENCES sys_employee(id) ON DELETE SET NULL;
UPDATE sys_department d JOIN (SELECT name,MIN(id) AS id FROM sys_employee GROUP BY name HAVING COUNT(*)=1) e
 ON e.name=d.manager SET d.manager_id=e.id WHERE d.manager_id IS NULL;
