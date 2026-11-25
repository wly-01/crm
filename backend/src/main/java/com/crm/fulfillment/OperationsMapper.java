package com.crm.fulfillment;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface OperationsMapper {
 @Select("SELECT id,order_no,customer_name,owner_id,status,fulfillment_status,created_at,confirmed_at FROM crm_sales_order WHERE status='已确认' ORDER BY id DESC") List<Map<String,Object>> orders();
 @Select("SELECT id,order_no,customer_name,owner_id,status FROM crm_sales_order WHERE id=#{id}") Map<String,Object> order(Long id);
 @Select("SELECT id,order_id,return_no,status,reason,created_at,inspection_revision FROM crm_order_return WHERE status IN ('待收货','差异待审批') ORDER BY id") List<Map<String,Object>> inspections();
 @Select("SELECT t.*,o.order_no,o.customer_name,e.name assignee_name,a.name applicant_name,r.status return_status FROM crm_after_sales_ticket t JOIN crm_sales_order o ON o.id=t.order_id LEFT JOIN sys_employee e ON e.id=t.assignee_id JOIN sys_employee a ON a.id=t.applicant_id LEFT JOIN crm_order_return r ON r.id=t.return_id ORDER BY t.id DESC") List<Map<String,Object>> tickets();
 @Select("SELECT * FROM crm_after_sales_ticket WHERE id=#{id} FOR UPDATE") Map<String,Object> lockTicket(Long id);
 @Select("SELECT id FROM crm_after_sales_ticket WHERE request_key=#{key}") Long byRequest(String key);
 @Select("SELECT DISTINCT e.id,e.name FROM sys_employee e JOIN sys_employee_role er ON er.employee_id=e.id JOIN sys_role r ON r.id=er.role_id WHERE e.status=1 AND e.employment_status=1 AND r.status=1 AND r.code='ROLE_AFTER_SALES' ORDER BY e.id") List<Map<String,Object>> agents();
 @Insert("INSERT INTO crm_after_sales_ticket(ticket_no,request_key,order_id,type,description,applicant_id,assignee_id) VALUES(#{ticketNo},#{requestKey},#{orderId},#{type},#{description},#{applicant},#{assignee})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_after_sales_ticket SET assignee_id=#{employee} WHERE id=#{id}") void assign(Long id,Long employee);
 @Update("UPDATE crm_after_sales_ticket SET status=#{status},resolution=#{note},closed_at=CASE WHEN #{status}='已结案' THEN NOW() ELSE NULL END WHERE id=#{id}") void update(Long id,String status,String note);
 @Update("UPDATE crm_after_sales_ticket SET return_id=#{returnId},status='处理中' WHERE id=#{id}") void linkReturn(Long id,Long returnId);
 @Insert("INSERT INTO crm_after_sales_return(ticket_id,return_id) VALUES(#{ticketId},#{returnId})") void returnLink(Long ticketId,Long returnId);
 @Select("SELECT r.* FROM crm_order_return r JOIN crm_after_sales_ticket t ON t.id=#{ticketId} AND t.order_id=r.order_id WHERE r.id=t.return_id OR EXISTS(SELECT 1 FROM crm_after_sales_return link WHERE link.ticket_id=t.id AND link.return_id=r.id) ORDER BY r.id DESC") List<Map<String,Object>> linkedReturns(Long ticketId);
 @Select("SELECT e.*,u.name operator_name FROM crm_after_sales_event e JOIN sys_employee u ON u.id=e.operator_id WHERE ticket_id=#{id} ORDER BY e.id") List<Map<String,Object>> events(Long id);
 @Insert("INSERT INTO crm_after_sales_event(ticket_id,action,note,operator_id) VALUES(#{id},#{action},#{note},#{employee})") void event(Long id,String action,String note,Long employee);
}
