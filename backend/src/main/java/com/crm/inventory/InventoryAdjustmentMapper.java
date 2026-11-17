package com.crm.inventory;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface InventoryAdjustmentMapper {
 @Select("SELECT * FROM crm_inventory_adjustment ORDER BY id DESC") List<Map<String,Object>> list();
 @Select("SELECT * FROM crm_inventory_adjustment WHERE id=#{id}") Map<String,Object> get(Long id);
 @Select("SELECT * FROM crm_inventory_adjustment WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Select("SELECT COALESCE(MAX(id),0) FROM crm_inventory_log WHERE product_id=#{id}") Long version(Long id);
 @Select("SELECT COUNT(*) FROM crm_inventory_adjustment WHERE product_id=#{id} AND status='待审批'") int pending(Long id);
 @Insert("""
 INSERT INTO crm_inventory_adjustment(request_key,product_id,product_name,action,stock_before,stock_after,reserved_before,log_version,quantity,reason,applicant_id,applicant_name,approver_id,approver_name)
 VALUES(#{key},#{product},#{name},#{action},#{before},#{after},#{reserved},#{version},#{quantity},#{reason},#{applicant},(SELECT name FROM sys_employee WHERE id=#{applicant}),#{approver},#{approverName})
 """) @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_inventory_adjustment SET status=#{status},reviewer_id=#{employee},reviewer_name=(SELECT name FROM sys_employee WHERE id=#{employee}),opinion=#{reason},reviewed_at=NOW() WHERE id=#{id} AND status='待审批'") int finish(Long id,String status,Long employee,String reason);
 @Insert("INSERT INTO crm_inventory_adjustment_event(adjustment_id,action,reason,operator_id,operator_name) VALUES(#{id},#{action},#{reason},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void event(Long id,String action,String reason,Long employee);
 @Select("SELECT * FROM crm_inventory_adjustment_event WHERE adjustment_id=#{id} ORDER BY id") List<Map<String,Object>> events(Long id);
 @Insert("""
 INSERT INTO crm_inventory_log(product_id,product_name,action,stock_before,stock_after,reserved_before,reserved_after,reason,operator_id,operator_name,adjustment_id)
 VALUES(#{product_id},#{product_name},#{action},#{stock_before},#{stock_after},#{reserved_before},#{reserved_before},#{reason},#{reviewer_id},#{reviewer_name},#{id})
 """) void movement(Map<String,Object> row);
}
