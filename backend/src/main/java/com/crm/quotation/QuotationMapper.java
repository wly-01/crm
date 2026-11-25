package com.crm.quotation;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper public interface QuotationMapper {
 @Select("SELECT q.*,e.name owner_name FROM crm_quotation q JOIN sys_employee e ON e.id=q.owner_id ORDER BY q.id DESC") List<Map<String,Object>> list();
 @Select("SELECT q.*,e.name owner_name FROM crm_quotation q JOIN sys_employee e ON e.id=q.owner_id WHERE q.id=#{id}") Map<String,Object> get(Long id);
 @Select("SELECT * FROM crm_quotation WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Select("SELECT id,name,price,unit,spec,status,stock-reserved_stock available_stock FROM crm_product WHERE id=#{id}") Map<String,Object> product(Long id);
 @Select("SELECT id,name,owner_id FROM crm_customer WHERE id=#{id}") Map<String,Object> customer(Long id);
 @Insert("INSERT INTO crm_quotation(quotation_no,customer_id,customer_name,owner_id,name,quotation_date,valid_until,request_json,price_snapshot,amount,special_reason,remark) VALUES(#{no},#{customer},#{customerName},#{owner},#{name},#{date},#{until},#{request},#{snapshot},#{amount},#{reason},#{remark})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_quotation SET name=#{name},quotation_date=#{date},valid_until=#{until},request_json=#{request},price_snapshot=#{snapshot},amount=#{amount},special_reason=#{reason},remark=#{remark},revision=revision+1,status='草稿',steps=NULL,rule_snapshot=NULL,applicant_id=NULL,current_step=1,accepted_at=NULL,customer_note=NULL WHERE id=#{id}") void edit(Map<String,Object> row);
 @Update("UPDATE crm_quotation SET status=#{status},steps=#{steps},rule_snapshot=#{rule},applicant_id=#{applicant},current_step=#{step} WHERE id=#{id}") void flow(Long id,String status,String steps,String rule,Long applicant,int step);
 @Update("UPDATE crm_quotation SET status=#{status},customer_note=#{note},accepted_at=CASE WHEN #{status}='客户已接受' THEN NOW() ELSE NULL END WHERE id=#{id}") void customerDecision(Long id,String status,String note);
 @Update("UPDATE crm_quotation SET status='已转订单',order_id=#{order} WHERE id=#{id}") void converted(Long id,Long order);
 @Insert("INSERT INTO crm_quotation_event(quotation_id,revision,action,note,operator_id,snapshot) VALUES(#{id},#{revision},#{action},#{note},#{employee},#{snapshot})") void event(Long id,int revision,String action,String note,Long employee,String snapshot);
 @Select("SELECT v.*,e.name operator_name FROM crm_quotation_event v JOIN sys_employee e ON e.id=v.operator_id WHERE quotation_id=#{id} ORDER BY v.id") List<Map<String,Object>> events(Long id);
 @Update("UPDATE crm_quotation SET approval_round=approval_round+1 WHERE id=#{id}") void nextRound(Long id);
}
