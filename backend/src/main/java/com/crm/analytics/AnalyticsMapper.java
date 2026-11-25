package com.crm.analytics;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface AnalyticsMapper {
 @Select("SELECT id,name,employee_no,department_id FROM sys_employee") List<Map<String,Object>> employees();
 @Select("SELECT id,name,parent_id FROM sys_department") List<Map<String,Object>> departments();
 @Select("SELECT id,name,owner_id,industry,level,vip,in_pool,created_at,last_follow_time FROM crm_customer") List<Map<String,Object>> customers();
 @Select("SELECT * FROM crm_order_financial") List<Map<String,Object>> orders();
 @Select("SELECT id,name,company,owner_id,status,in_pool,pool_reason,created_at,contacted_at,converted_at,converted_customer_id FROM crm_lead") List<Map<String,Object>> leads();
 @Select("SELECT id,customer_id,method,content,owner_id,owner_name,COALESCE(follow_time,created_at) AS created_at,next_contact_at FROM crm_follow WHERE method IS NULL OR method<>'提醒调整'") List<Map<String,Object>> follows();
 @Select("SELECT * FROM crm_order_receipt WHERE status='有效'") List<Map<String,Object>> receipts();
 @Select("SELECT * FROM crm_order_refund") List<Map<String,Object>> refunds();
 @Select("SELECT p.*,c.owner_id contract_owner_id,(SELECT r.order_id FROM crm_order_receipt r WHERE r.active_legacy_id=p.id LIMIT 1) linked_order_id FROM crm_payment p JOIN crm_contract c ON c.contract_no=p.contract_no") List<Map<String,Object>> legacy();
}
