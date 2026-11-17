package com.crm.attachment;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface AttachmentMapper {
 String META="id,business_type,business_id,original_name,media_type,byte_size,sha256,remark,status,uploaded_by,uploader_name,created_at,removed_by,remover_name,removed_at,remove_reason";
 @Select("SELECT id,owner_id,contract_no label FROM crm_contract WHERE id=#{id}") Map<String,Object> contract(Long id);
 @Select("SELECT id,owner_id,contract_no label FROM crm_contract WHERE id=#{id} FOR UPDATE") Map<String,Object> lockContract(Long id);
 @Select("SELECT id,owner_id,order_no label FROM crm_sales_order WHERE id=#{id}") Map<String,Object> order(Long id);
 @Select("SELECT id,owner_id,order_no label FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("SELECT s.order_id,o.owner_id,s.shipment_no label FROM crm_shipment s JOIN crm_sales_order o ON o.id=s.order_id WHERE s.id=#{id}") Map<String,Object> shipment(Long id);
 @Select("SELECT r.order_id,o.owner_id,r.reference_no label FROM crm_order_receipt r JOIN crm_sales_order o ON o.id=r.order_id WHERE r.id=#{id}") Map<String,Object> receipt(Long id);
 @Select("SELECT r.order_id,o.owner_id,r.reference_no label FROM crm_order_refund r JOIN crm_sales_order o ON o.id=r.order_id WHERE r.id=#{id}") Map<String,Object> refund(Long id);
 @Select("SELECT "+META+" FROM crm_business_attachment WHERE business_type=#{type} AND business_id=#{id} ORDER BY id DESC") List<Map<String,Object>> list(String type,Long id);
 @Select("SELECT "+META+" FROM crm_business_attachment WHERE id=#{id}") Map<String,Object> get(Long id);
 @Select("SELECT "+META+" FROM crm_business_attachment WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Select("SELECT chunk_no,chunk_data FROM crm_attachment_chunk WHERE attachment_id=#{id} ORDER BY chunk_no") List<Map<String,Object>> chunks(Long id);
 @Insert("INSERT INTO crm_attachment_chunk(attachment_id,chunk_no,chunk_data) VALUES(#{id},#{number},#{bytes})") void chunk(Long id,int number,byte[] bytes);
 @Select("SELECT COUNT(*) total,COALESCE(SUM(byte_size),0) bytes,COALESCE(SUM(status='正常'),0) active FROM crm_business_attachment WHERE business_type=#{type} AND business_id=#{id}") Map<String,Object> usage(String type,Long id);
 @Select("SELECT COUNT(*) FROM crm_business_attachment WHERE business_type=#{type} AND business_id=#{id}") int count(String type,Long id);
 @Insert("""
 INSERT INTO crm_business_attachment(request_key,business_type,business_id,original_name,media_type,byte_size,sha256,remark,uploaded_by,uploader_name)
 VALUES(#{key},#{type},#{target},#{name},#{media},#{size},#{hash},#{remark},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))
 """) @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_business_attachment SET status='已移除',removed_by=#{employee},remover_name=(SELECT name FROM sys_employee WHERE id=#{employee}),removed_at=NOW(),remove_reason=#{reason} WHERE id=#{id} AND status='正常'") int remove(Long id,Long employee,String reason);
 @Update("UPDATE crm_business_attachment SET status='正常' WHERE id=#{id} AND status='已移除'") int restore(Long id);
 @Insert("INSERT INTO crm_attachment_event(attachment_id,action,reason,operator_id,operator_name) VALUES(#{id},#{action},#{reason},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void event(Long id,String action,String reason,Long employee);
 @Select("SELECT * FROM crm_attachment_event WHERE attachment_id=#{id} ORDER BY id") List<Map<String,Object>> events(Long id);
}
