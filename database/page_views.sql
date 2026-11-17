USE crm;
SET NAMES utf8mb4;

-- View aliases follow the current frontend fields; counts are calculated live.
CREATE OR REPLACE VIEW v_department_page AS
SELECT d.id, d.parent_id AS parentId, d.name, d.code, d.manager,
       d.sort_order AS sortOrder, d.status,
       (SELECT COUNT(*) FROM sys_employee e
        WHERE e.department_id=d.id AND e.employment_status=1) AS memberCount,
       DATE_FORMAT(d.created_at,'%Y-%m-%d') AS createTime
FROM sys_department d;

CREATE OR REPLACE VIEW v_employee_page AS
SELECT e.id, e.employee_no AS employeeNo, e.name,
       e.department_id AS departmentId, d.name AS department,
       e.position, e.mobile AS phone, e.email, e.wechat, e.birth, e.gender, e.remark,
       CASE WHEN e.status=1 AND e.employment_status=1 THEN CONVERT(0xE59CA8E8818C USING utf8mb4)
            ELSE CONVERT(0xE7A6BBE8818C USING utf8mb4) END AS status,
       e.status AS accountStatus,
       DATE_FORMAT(e.created_at,'%Y-%m-%d') AS createTime
FROM sys_employee e LEFT JOIN sys_department d ON d.id=e.department_id;

CREATE OR REPLACE VIEW v_role_page AS
SELECT r.id, r.name, r.code, r.description AS `desc`,
       CASE r.status WHEN 1 THEN CONVERT(0xE590AFE794A8 USING utf8mb4)
            ELSE CONVERT(0xE5819CE794A8 USING utf8mb4) END AS status,
       (SELECT COUNT(*) FROM sys_employee_role er
        JOIN sys_employee e ON e.id=er.employee_id
        WHERE er.role_id=r.id AND e.employment_status=1) AS memberCount,
       DATE_FORMAT(r.created_at,'%Y-%m-%d') AS createTime
FROM sys_role r;
