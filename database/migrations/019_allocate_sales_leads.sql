USE crm;
DELIMITER $$
CREATE PROCEDURE crm_seed_sales_leads_20261113()
BEGIN
 DECLARE finished INT DEFAULT 0;
 DECLARE employee BIGINT UNSIGNED;
 DECLARE employee_name VARCHAR(100);
 DECLARE current_count INT;
 DECLARE target_count INT;
 DECLARE seq INT DEFAULT 0;
 DECLARE lead_id BIGINT UNSIGNED;
 DECLARE assigned_count INT DEFAULT 0;
 DECLARE created_count INT DEFAULT 0;
 DECLARE employees CURSOR FOR
 SELECT e.id,e.name FROM sys_employee e WHERE e.status=1 AND e.employment_status=1
 AND EXISTS(SELECT 1 FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=e.id AND r.status=1 AND r.code IN('ROLE_SALESPERSON','ROLE_SALES','ROLE_SALES_MANAGER')) ORDER BY e.id;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished=1;
 DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
 START TRANSACTION;
 SELECT id FROM sys_employee ORDER BY id FOR UPDATE;
 SELECT id FROM crm_lead ORDER BY id FOR UPDATE;
 OPEN employees;
 employee_loop: LOOP
  FETCH employees INTO employee,employee_name;
  IF finished=1 THEN LEAVE employee_loop; END IF;
  SET target_count=3+MOD(seq,3);
  SELECT COUNT(*) INTO current_count FROM crm_lead WHERE owner_id=employee AND in_pool=0 AND status<>'已转化';
  WHILE current_count<target_count DO
   SELECT MIN(id) INTO lead_id FROM crm_lead WHERE in_pool=1 AND status<>'已转化' AND pool_reason='销售离职释放，急需尽快分配';
   IF lead_id IS NULL THEN SELECT MIN(id) INTO lead_id FROM crm_lead WHERE in_pool=1 AND status<>'已转化'; END IF;
   IF lead_id IS NOT NULL THEN
    UPDATE crm_lead SET owner_id=employee,owner_name=employee_name,in_pool=0,enter_pool_time=NULL,pool_reason=NULL WHERE id=lead_id;
    SET assigned_count=assigned_count+1;
   ELSE
    SET created_count=created_count+1;
    INSERT INTO crm_lead(name,company,contact,source,status,owner_id,owner_name,in_pool,remark)
    VALUES(CONCAT('栖居',employee,'-',current_count+1,'民宿采购需求'),CONCAT('栖居',employee,'-',current_count+1,'民宿运营有限公司'),CONCAT('1960000',LPAD(employee*10+current_count+1,4,'0')),
      ELT(1+MOD(created_count,4),'转介绍','线上平台','主动开发','展会'),'新线索',employee,employee_name,0,
      CONCAT('20261113销售线索分配测试数据；虚构公司和联系方式；',ELT(1+MOD(created_count,4),'每月补货一次性拖鞋2000双','每月补货牙刷洗漱套装1500套','每季度更换纯棉床品80套','每季度采购纯棉毛巾浴巾200条')));
   END IF;
   SET current_count=current_count+1;
  END WHILE;
  SET seq=seq+1;
 END LOOP;
 CLOSE employees;
 COMMIT;
 SELECT seq AS sales_employees,assigned_count AS assigned_from_pool,created_count AS created_demo_leads;
END$$
DELIMITER ;
CALL crm_seed_sales_leads_20261113();
DROP PROCEDURE crm_seed_sales_leads_20261113;
SELECT e.employee_no,e.name,COUNT(l.id) active_leads FROM sys_employee e LEFT JOIN crm_lead l ON l.owner_id=e.id AND l.in_pool=0 AND l.status<>'已转化'
WHERE e.status=1 AND e.employment_status=1 AND EXISTS(SELECT 1 FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=e.id AND r.status=1 AND r.code IN('ROLE_SALESPERSON','ROLE_SALES','ROLE_SALES_MANAGER')) GROUP BY e.id,e.employee_no,e.name ORDER BY e.id;
