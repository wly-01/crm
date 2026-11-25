package com.crm.customer;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface CustomerWorkspaceMapper {
 @Select("SELECT c.*,e.name AS current_owner FROM crm_customer c LEFT JOIN sys_employee e ON e.id=c.owner_id WHERE c.id=#{id}") Map<String,Object> customer(Long id);
 @Select("SELECT id,name,position,phone,email,is_main FROM crm_contact WHERE customer_id=#{id} ORDER BY is_main DESC,id") List<Map<String,Object>> contacts(Long id);
 @Select("SELECT f.id,f.method,f.content,f.owner_id,f.owner_name,f.created_at,f.next_contact_at,f.contact_person,f.follow_time,f.result,f.lead_id,l.name origin_lead_name FROM crm_follow f LEFT JOIN crm_lead l ON l.id=f.lead_id WHERE f.customer_id=#{id} ORDER BY COALESCE(f.follow_time,f.created_at) DESC,f.id DESC") List<Map<String,Object>> follows(Long id);
 @Select("SELECT id,order_no,owner_id,status,original_amount,discount_amount,payable_amount,returned_amount,net_amount,received_amount,refunded_amount,outstanding_amount,created_at,confirmed_at FROM crm_order_financial WHERE customer_id=#{id} ORDER BY created_at DESC,id DESC") List<Map<String,Object>> orders(Long id);
 @Select("""
 <script>
 SELECT i.product_id,MAX(i.product_name) product_name,SUM(i.quantity)-COALESCE(MAX(ret.qty),0) quantity,
 SUM(i.payable_amount)-COALESCE(MAX(ret.amount),0) purchased_amount,MAX(o.confirmed_at) last_purchase
 FROM crm_order_item i JOIN crm_sales_order o ON o.id=i.order_id
 LEFT JOIN (SELECT ri.product_id,SUM(COALESCE(ri.settled_quantity,ri.quantity)) qty,SUM(ri.refund_amount) amount FROM crm_order_return_item ri JOIN crm_order_return r ON r.id=ri.return_id JOIN crm_sales_order ro ON ro.id=r.order_id
 WHERE ro.customer_id=#{id} AND ro.status='已确认' AND r.status IN('待退款','已完成')
 <choose><when test="orders != null and !orders.isEmpty()">AND ro.id IN <foreach collection="orders" item="oid" open="(" separator="," close=")">#{oid}</foreach></when><otherwise>AND 1=0</otherwise></choose>
 GROUP BY ri.product_id) ret ON ret.product_id=i.product_id
 WHERE o.customer_id=#{id} AND o.status='已确认'
 <choose><when test="orders != null and !orders.isEmpty()">AND o.id IN <foreach collection="orders" item="oid" open="(" separator="," close=")">#{oid}</foreach></when><otherwise>AND 1=0</otherwise></choose>
 GROUP BY i.product_id ORDER BY last_purchase DESC
 </script>
 """) List<Map<String,Object>> purchased(Long id,@Param("orders") List<Long> orders);
 @Select("""
 SELECT x.*,GREATEST(x.first_due_date,COALESCE(DATE_ADD(x.last_purchase,INTERVAL x.cycle_days DAY),x.first_due_date),COALESCE(x.snooze_until,x.first_due_date)) AS due_date
 FROM (SELECT p.*,c.name AS customer_name,c.owner_id,c.owner_name,r.name AS product_name,r.unit,
 (SELECT DATE(MAX(o.confirmed_at)) FROM crm_sales_order o JOIN crm_order_item i ON i.order_id=o.id WHERE o.customer_id=p.customer_id AND i.product_id=p.product_id AND o.status='已确认') AS last_purchase
 FROM crm_repurchase_plan p JOIN crm_customer c ON c.id=p.customer_id JOIN crm_product r ON r.id=p.product_id) x
 ORDER BY due_date,x.id
 """) List<Map<String,Object>> plans();
 @Select("SELECT f.customer_id,c.name AS customer_name,c.owner_id,c.owner_name,f.content,f.next_contact_at,DATE(f.next_contact_at) AS due_date FROM crm_customer c JOIN crm_follow f ON f.id=(SELECT f2.id FROM crm_follow f2 WHERE f2.customer_id=c.id AND (f2.method IS NULL OR f2.method<>'提醒调整') ORDER BY COALESCE(f2.follow_time,f2.created_at) DESC,f2.id DESC LIMIT 1) WHERE c.in_pool=0 AND f.next_contact_at IS NOT NULL ORDER BY f.next_contact_at") List<Map<String,Object>> contactReminders();
 @Select("SELECT id,name,unit FROM crm_product WHERE status='在售' ORDER BY category,name") List<Map<String,Object>> products();
 @Select("SELECT name FROM sys_employee WHERE id=#{id}") String employeeName(Long id);
 @Select("SELECT * FROM crm_repurchase_plan WHERE id=#{id} AND customer_id=#{customerId} FOR UPDATE") Map<String,Object> lockPlan(Long customerId,Long id);
 @Select("SELECT COUNT(*) FROM crm_repurchase_plan WHERE customer_id=#{customerId} AND product_id=#{productId} AND (#{id} IS NULL OR id<>#{id})") int duplicates(Map<String,Object> row);
 @Insert("INSERT INTO crm_repurchase_plan(customer_id,product_id,cycle_days,first_due_date,enabled,remark,created_by) VALUES(#{customerId},#{productId},#{cycleDays},#{firstDueDate},#{enabled},#{remark},#{createdBy})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insertPlan(Map<String,Object> row);
 @Update("UPDATE crm_repurchase_plan SET product_id=#{productId},cycle_days=#{cycleDays},first_due_date=#{firstDueDate},enabled=#{enabled},remark=#{remark},snooze_until=NULL WHERE id=#{id}") void updatePlan(Map<String,Object> row);
 @Update("UPDATE crm_repurchase_plan SET snooze_until=#{date} WHERE id=#{id}") void snooze(Long id,java.time.LocalDate date);
 @Delete("DELETE FROM crm_repurchase_plan WHERE id=#{id}") void deletePlan(Long id);
 @Insert("INSERT INTO crm_follow(customer_id,customer_name,method,content,owner_id,owner_name,next_contact_at) VALUES(#{customerId},#{customerName},#{method},#{content},#{ownerId},#{ownerName},#{nextContactAt})") void follow(Map<String,Object> row);
 @Update("UPDATE crm_customer SET last_follow_time=NOW() WHERE id=#{id}") void touch(Long id);
}
