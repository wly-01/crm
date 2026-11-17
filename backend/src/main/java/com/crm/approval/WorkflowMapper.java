package com.crm.approval;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface WorkflowMapper {
 @Select("SELECT a.*,e.name approver_name,u.name reviewer_name,o.order_no,o.customer_name,o.owner_id FROM crm_approval a LEFT JOIN sys_employee e ON e.id=a.approver_id LEFT JOIN sys_employee u ON u.id=a.reviewer_id LEFT JOIN crm_sales_order o ON o.id=a.order_id ORDER BY a.id DESC") List<Map<String,Object>> list();
 @Select("SELECT * FROM crm_approval WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Select("SELECT * FROM crm_approval WHERE business_type=#{type} AND reference_id=#{ref} AND status IN('审批中','已通过') ORDER BY id DESC LIMIT 1") Map<String,Object> active(String type,Long ref);
 @Select("SELECT * FROM crm_approval WHERE business_type=#{type} AND reference_id=#{ref} ORDER BY id DESC LIMIT 1") Map<String,Object> latest(String type,Long ref);
 @Select("SELECT * FROM crm_approval WHERE order_id=#{id} AND business_type IS NOT NULL ORDER BY id DESC") List<Map<String,Object>> forOrder(Long id);
 @Select("SELECT * FROM crm_approval_event WHERE approval_id=#{id} ORDER BY id") List<Map<String,Object>> events(Long id);
 @Select("SELECT e.id,e.name,e.department_id,GROUP_CONCAT(r.code) roles FROM sys_employee e JOIN sys_employee_role er ON er.employee_id=e.id JOIN sys_role r ON r.id=er.role_id AND r.status=1 WHERE e.status=1 AND e.employment_status=1 GROUP BY e.id ORDER BY e.id") List<Map<String,Object>> employees();
 @Select("SELECT id,parent_id,manager_id FROM sys_department") List<Map<String,Object>> departments();
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id}") Map<String,Object> order(Long id);
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("SELECT * FROM crm_order_return WHERE id=#{id}") Map<String,Object> returnRow(Long id);
 @Select("SELECT * FROM crm_order_item WHERE order_id=#{id} ORDER BY id") List<Map<String,Object>> items(Long id);
 @Select("SELECT * FROM crm_order_return_item WHERE return_id=#{id} ORDER BY product_id") List<Map<String,Object>> returnItems(Long id);
 @Select("SELECT id FROM crm_order_price_log WHERE order_id=#{id} ORDER BY id DESC LIMIT 1") Long logVersion(Long id);
 @Insert("INSERT INTO crm_approval(type,title,applicant,status,business_type,order_id,reference_id,applicant_id,approver_id,before_amount,requested_amount,reason,fingerprint,snapshot) VALUES(#{type},#{title},(SELECT name FROM sys_employee WHERE id=#{applicantId}),'审批中',#{businessType},#{orderId},#{referenceId},#{applicantId},#{approverId},#{beforeAmount},#{requestedAmount},#{reason},#{fingerprint},#{snapshot})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_approval SET approver_id=#{employee} WHERE id=#{id}") void assign(Long id,Long employee);
 @Update("UPDATE crm_approval SET status=#{status},reviewed_at=CASE WHEN reviewed_at IS NULL AND #{reviewer} IS NOT NULL THEN NOW() ELSE reviewed_at END,reviewer_id=COALESCE(reviewer_id,#{reviewer}),opinion=CASE WHEN #{status} IN('已通过','已驳回') OR opinion IS NULL THEN #{reason} ELSE opinion END WHERE id=#{id}") void status(Long id,String status,Long reviewer,String reason);
 @Insert("INSERT INTO crm_approval_event(approval_id,action,reason,operator_id,operator_name) VALUES(#{id},#{action},#{reason},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void event(Long id,String action,String reason,Long employee);
}
