package com.crm.auth;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface DataScopeMapper {
 @Select("""
 WITH RECURSIVE managed(id,depth) AS (
 SELECT d.id,0 FROM sys_department d JOIN sys_employee me ON me.id=#{id} WHERE d.id=me.department_id OR d.manager_id=me.id
 UNION ALL SELECT d.id,m.depth+1 FROM sys_department d JOIN managed m ON d.parent_id=m.id WHERE m.depth<20
 ) SELECT DISTINCT e.id FROM sys_employee e WHERE e.id=#{id} OR e.department_id IN(SELECT id FROM managed)
 """) List<Long> managedEmployees(Long id);
 @Select("SELECT id,owner_id,in_pool FROM crm_customer WHERE id=#{id} FOR UPDATE") Map<String,Object> lockCustomer(Long id);
 @Select("SELECT id,owner_id FROM crm_contract WHERE contract_no=#{no} LIMIT 1") Map<String,Object> contract(String no);
 @Select("SELECT id,owner_id,in_pool FROM crm_customer WHERE id=#{id}") Map<String,Object> customer(Long id);
 @Select("SELECT id,name,employee_no FROM sys_employee WHERE status=1 AND employment_status=1 ORDER BY employee_no") List<Map<String,Object>> employees();
 @Select("SELECT * FROM crm_order_financial WHERE customer_id=#{id} ORDER BY id DESC") List<Map<String,Object>> customerOrders(Long id);
}
