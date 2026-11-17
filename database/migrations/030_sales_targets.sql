USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_sales_order ADD COLUMN confirmed_at DATETIME NULL COMMENT '订单确认时间，用于业绩统计';
UPDATE crm_sales_order SET confirmed_at=updated_at WHERE status='已确认';
CREATE TABLE crm_sales_target (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 employee_id BIGINT UNSIGNED NOT NULL, department_id BIGINT UNSIGNED NOT NULL,
 name VARCHAR(150) NOT NULL, period VARCHAR(10) NOT NULL,
 start_date DATE NOT NULL, end_date DATE NOT NULL, amount DECIMAL(14,2) NOT NULL,
 created_by BIGINT UNSIGNED NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_employee_period(employee_id,period,start_date),
 INDEX idx_target_department(department_id,start_date)
) COMMENT='销售人员业务目标；完成额按已确认销售订单统计';
START TRANSACTION;
UPDATE sys_employee SET department_id=23 WHERE id=5;
UPDATE sys_employee SET department_id=24 WHERE id IN(7,12,109,110);
UPDATE sys_employee SET department_id=25 WHERE id IN(6,8,113,114,115);
UPDATE sys_employee SET department_id=33 WHERE id IN(117,118,111,112,116);
UPDATE sys_department SET manager_id=117 WHERE id=33;
INSERT INTO crm_sales_target(employee_id,department_id,name,period,start_date,end_date,amount,created_by)
SELECT e.id,e.department_id,CONCAT(DATE_FORMAT(CURDATE(),'%Y年%m月'),'个人销售目标'),'月度',DATE_FORMAT(CURDATE(),'%Y-%m-01'),LAST_DAY(CURDATE()),
CASE e.id WHEN 7 THEN 160000 WHEN 6 THEN 150000 WHEN 117 THEN 150000 WHEN 118 THEN 130000 WHEN 12 THEN 65000 WHEN 109 THEN 100000 WHEN 110 THEN 95000 WHEN 8 THEN 90000 WHEN 113 THEN 85000 WHEN 114 THEN 80000 WHEN 115 THEN 75000 WHEN 111 THEN 95000 WHEN 112 THEN 90000 WHEN 116 THEN 80000 END,5
FROM sys_employee e WHERE e.id IN(7,12,109,110,6,8,113,114,115,117,118,111,112,116);
INSERT IGNORE INTO sys_role_permission(role_id,permission_id) SELECT r.id,p.id FROM sys_role r CROSS JOIN sys_permission p WHERE p.code='target';
COMMIT;
