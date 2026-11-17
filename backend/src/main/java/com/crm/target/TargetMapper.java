package com.crm.target;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface TargetMapper {
 @Select("""
 SELECT t.*,e.name AS employee_name,e.employee_no,d.name AS department,
 COALESCE((SELECT SUM(o.net_amount) FROM crm_order_financial o WHERE o.owner_id=t.employee_id AND o.status='已确认' AND o.confirmed_at>=t.start_date AND o.confirmed_at<DATE_ADD(t.end_date,INTERVAL 1 DAY)),0) AS actual
 FROM crm_sales_target t JOIN sys_employee e ON e.id=t.employee_id JOIN sys_department d ON d.id=t.department_id
 ORDER BY d.sort_order,d.id,t.start_date DESC,e.employee_no
 """) List<Map<String,Object>> list();
 @Select("""
 SELECT e.id,e.employee_no,e.name,e.department_id,d.name AS department FROM sys_employee e JOIN sys_department d ON d.id=e.department_id
 WHERE e.status=1 AND e.employment_status=1 AND d.parent_id=(SELECT id FROM sys_department WHERE name='销售中心' LIMIT 1)
 AND EXISTS(SELECT 1 FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=e.id AND r.code IN ('ROLE_SALES_MANAGER','ROLE_SALESPERSON','ROLE_SALES'))
 AND NOT EXISTS(SELECT 1 FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=e.id AND r.code='ROLE_ADMIN') ORDER BY d.sort_order,d.id,e.employee_no
 """) List<Map<String,Object>> staff();
 @Select("SELECT * FROM crm_sales_target WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Select("SELECT COUNT(*) FROM crm_sales_target WHERE employee_id=#{employeeId} AND period=#{period} AND start_date=#{startDate} AND (#{id} IS NULL OR id<>#{id})") int duplicates(Map<String,Object> data);
 @Insert("INSERT INTO crm_sales_target(employee_id,department_id,name,period,start_date,end_date,amount,created_by) VALUES(#{employeeId},#{departmentId},#{name},#{period},#{startDate},#{endDate},#{amount},#{createdBy})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> data);
 @Update("UPDATE crm_sales_target SET employee_id=#{employeeId},department_id=#{departmentId},name=#{name},period=#{period},start_date=#{startDate},end_date=#{endDate},amount=#{amount} WHERE id=#{id}") void update(Map<String,Object> data);
 @Delete("DELETE FROM crm_sales_target WHERE id=#{id}") void delete(Long id);
}
