package com.crm.approval;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface ContractApprovalMapper {
 @Select("SELECT id,sha256 FROM crm_business_attachment WHERE business_type='CONTRACT' AND business_id=#{id} AND status='正常' ORDER BY id") List<Map<String,Object>> attachments(Long id);
 @Update("UPDATE crm_contract SET status='待签署' WHERE id=#{id} AND status='执行中'") void resetExecution(Long id);
 @Select("SELECT * FROM crm_contract WHERE id=#{id} FOR UPDATE") Map<String,Object> lockContract(Long id);
 @Select("SELECT * FROM crm_contract WHERE id=#{id}") Map<String,Object> contract(Long id);
 @Select("SELECT * FROM crm_contract_approval_state WHERE contract_id=#{id}") Map<String,Object> state(Long id);
 @Insert("INSERT INTO crm_contract_approval_state(contract_id) VALUES(#{id})") void initialize(Long id);
 @Update("UPDATE crm_contract_approval_state SET status=#{status},approved_fingerprint=#{fingerprint} WHERE contract_id=#{id}") void writeState(Long id,String status,String fingerprint);
 @Select("SELECT a.*,c.contract_no,c.customer_name,c.owner_id,e.name applicant FROM crm_contract_approval a JOIN crm_contract c ON c.id=a.contract_id LEFT JOIN sys_employee e ON e.id=a.applicant_id ORDER BY a.id DESC") List<Map<String,Object>> list();
 @Select("SELECT * FROM crm_contract_approval WHERE id=#{id}") Map<String,Object> get(Long id);
 @Select("SELECT * FROM crm_contract_approval WHERE id=#{id} FOR UPDATE") Map<String,Object> lock(Long id);
 @Insert("INSERT INTO crm_contract_approval(contract_id,applicant_id,steps,fingerprint,snapshot,rule_snapshot,reason) VALUES(#{contract},#{applicant},#{steps},#{fingerprint},#{snapshot},#{rule},#{reason})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Update("UPDATE crm_contract_approval SET status=#{status},steps=#{steps},current_step=#{step} WHERE id=#{id}") void update(Long id,String status,String steps,int step);
 @Update("UPDATE crm_contract_approval SET status='已失效' WHERE contract_id=#{id} AND status='审批中'") void invalidate(Long id);
 @Select("SELECT COUNT(*) FROM crm_contract_approval WHERE contract_id=#{id}") int history(Long id);
 @Delete("DELETE FROM crm_contract_approval_state WHERE contract_id=#{id}") void deleteState(Long id);
}
