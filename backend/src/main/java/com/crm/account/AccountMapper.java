package com.crm.account;
import org.apache.ibatis.annotations.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Mapper
public interface AccountMapper {
 @Select("SELECT * FROM crm_order_financial ORDER BY id DESC") List<Map<String,Object>> list();
 @Select("SELECT * FROM crm_order_financial WHERE id=#{id}") Map<String,Object> account(Long id);
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("SELECT * FROM crm_order_receipt WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> receipts(Long id);
 @Select("SELECT * FROM crm_order_account_event WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> events(Long id);
 @Select("SELECT * FROM crm_order_refund WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> settlements(Long id);
 @Select("SELECT COUNT(*) FROM crm_order_receipt WHERE request_key=#{key} OR (reference_no=#{reference} AND status='有效')") int duplicate(String key,String reference);
 @Insert("INSERT INTO crm_order_receipt(order_id,request_key,amount,received_date,method,reference_no,reason,legacy_payment_id,operator_id,operator_name) VALUES(#{orderId},#{requestKey},#{amount},#{receivedDate},#{method},#{referenceNo},#{reason},#{legacyId},#{employeeId},(SELECT name FROM sys_employee WHERE id=#{employeeId}))") void insert(Map<String,Object> row);
 @Select("SELECT * FROM crm_order_receipt WHERE id=#{id} AND order_id=#{orderId} FOR UPDATE") Map<String,Object> lockReceipt(Long orderId,Long id);
 @Update("UPDATE crm_order_receipt SET status='已作废',void_reason=#{reason},void_at=NOW(),void_by=(SELECT name FROM sys_employee WHERE id=#{employeeId}) WHERE id=#{id}") void voidReceipt(Long id,String reason,Long employeeId);
 @Update("UPDATE crm_sales_order SET payment_due_date=#{date} WHERE id=#{id}") void due(Long id,LocalDate date);
 @Insert("INSERT INTO crm_order_account_event(order_id,action,reason,operator_id,operator_name) VALUES(#{id},#{action},#{reason},#{employeeId},(SELECT name FROM sys_employee WHERE id=#{employeeId}))") void event(Long id,String action,String reason,Long employeeId);
 @Select("SELECT p.* FROM crm_payment p WHERE p.customer_name=#{customer} AND p.received>0 AND NOT EXISTS(SELECT 1 FROM crm_order_receipt r WHERE r.active_legacy_id=p.id) ORDER BY p.id") List<Map<String,Object>> legacy(String customer);
 @Select("SELECT * FROM crm_payment WHERE id=#{id} FOR UPDATE") Map<String,Object> lockLegacy(Long id);
 @Select("SELECT COUNT(*) FROM crm_order_receipt WHERE active_legacy_id=#{id}") int legacyUsed(Long id);
 @Select("SELECT COUNT(*) FROM crm_order_receipt WHERE legacy_payment_id=#{id}") int legacyHistory(Long id);
 @Select("SELECT order_id,SUM(amount) amount FROM crm_order_receipt WHERE status='有效' AND received_date>=#{start} AND received_date<#{end} GROUP BY order_id") List<Map<String,Object>> periodReceipts(LocalDate start,LocalDate end);
 @Select("SELECT order_id,SUM(amount) amount FROM crm_order_refund WHERE created_at>=#{start} AND created_at<#{end} GROUP BY order_id") List<Map<String,Object>> periodRefunds(LocalDate start,LocalDate end);
}
