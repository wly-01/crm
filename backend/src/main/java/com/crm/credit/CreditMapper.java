package com.crm.credit;
import org.apache.ibatis.annotations.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Mapper
public interface CreditMapper {
 @Select("SELECT id,name,owner_id,credit_enabled,credit_limit,payment_mode,payment_days,payment_anchor,credit_revision FROM crm_customer WHERE id=#{id}") Map<String,Object> customer(Long id);
 @Select("SELECT id,name,owner_id,credit_enabled,credit_limit,payment_mode,payment_days,payment_anchor,credit_revision FROM crm_customer WHERE id=#{id} FOR UPDATE") Map<String,Object> lockCustomer(Long id);
 @Select("SELECT id FROM crm_customer ORDER BY id DESC") List<Long> customers();
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id}") Map<String,Object> order(Long id);
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("""
 SELECT COALESCE(SUM(outstanding_amount),0) exposure,
 COALESCE(SUM(CASE WHEN payment_due_date<CURRENT_DATE THEN outstanding_amount ELSE 0 END),0) overdue,
 SUM(CASE WHEN payment_due_date<CURRENT_DATE AND outstanding_amount>0 THEN 1 ELSE 0 END) overdue_count
 FROM crm_order_financial WHERE customer_id=#{id} AND status='已确认'
 """) Map<String,Object> balance(Long id);
 @Select("SELECT * FROM crm_order_financial WHERE id=#{id}") Map<String,Object> financial(Long id);
 @Update("UPDATE crm_customer SET credit_enabled=#{enabled},credit_limit=#{limit},payment_mode=#{mode},payment_days=#{days},payment_anchor=#{anchor},credit_revision=credit_revision+1 WHERE id=#{id} AND credit_revision=#{revision}") int policy(Long id,boolean enabled,BigDecimal limit,String mode,int days,String anchor,int revision);
 @Insert("INSERT INTO crm_customer_credit_event(customer_id,before_json,after_json,reason,operator_id,operator_name) VALUES(#{id},#{before},#{after},#{reason},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void event(Long id,String before,String after,String reason,Long employee);
 @Select("SELECT * FROM crm_customer_credit_event WHERE customer_id=#{id} ORDER BY id DESC") List<Map<String,Object>> events(Long id);
 @Update("UPDATE crm_sales_order SET payment_terms_json=#{terms},payment_due_date=COALESCE(payment_due_date,#{date}) WHERE id=#{id}") void terms(Long id,String terms,LocalDate date);
 @Update("UPDATE crm_sales_order SET payment_due_date=#{date} WHERE id=#{id} AND payment_due_date IS NULL") int signedDue(Long id,LocalDate date);
 @Insert("INSERT INTO crm_order_account_event(order_id,action,reason,operator_id,operator_name) VALUES(#{id},'自动设置账期',#{reason},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void orderEvent(Long id,String reason,Long employee);
 @Update("UPDATE crm_approval SET credit_fingerprint=#{fingerprint},snapshot=JSON_SET(snapshot,'$.credit',CAST(#{snapshot} AS JSON)) WHERE id=#{id}") void approval(Long id,String fingerprint,String snapshot);
}
