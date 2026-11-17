package com.crm.approval;
import org.apache.ibatis.annotations.*;
import java.util.*;
import java.time.LocalDateTime;
@Mapper
public interface ApprovalStageMapper {
 @Select("SELECT * FROM crm_approval_rule ORDER BY business_type") List<Map<String,Object>> rules();
 @Select("SELECT * FROM crm_approval_rule WHERE business_type=#{type}") Map<String,Object> rule(String type);
 @Select("SELECT * FROM crm_approval_rule WHERE business_type=#{type} FOR UPDATE") Map<String,Object> lockRule(String type);
 @Update("UPDATE crm_approval_rule SET discount_floor=#{floor},reminder_hours=#{reminder},escalation_hours=#{escalation},stages=#{stages},revision=revision+1,updated_by=#{employee} WHERE business_type=#{type} AND revision=#{revision}") int updateRule(String type,java.math.BigDecimal floor,int reminder,int escalation,String stages,int revision,Long employee);
 @Select("SELECT s.*,e.name approver_name,r.name reviewer_name FROM crm_approval_step s LEFT JOIN sys_employee e ON e.id=s.approver_id LEFT JOIN sys_employee r ON r.id=s.reviewer_id WHERE s.approval_id=#{id} ORDER BY sequence_no") List<Map<String,Object>> steps(Long id);
 @Select("SELECT * FROM crm_approval_step WHERE approval_id=#{id} AND sequence_no=#{seq} FOR UPDATE") Map<String,Object> lockStep(Long id,int seq);
 @Insert("INSERT INTO crm_approval_step(approval_id,sequence_no,role_code,approver_id,status,started_at,due_at) VALUES(#{approvalId},#{seq},#{role},#{approver},#{status},#{started},#{due})") void insertStep(Long approvalId,int seq,String role,Long approver,String status,LocalDateTime started,LocalDateTime due);
 @Update("UPDATE crm_approval SET rule_snapshot=#{snapshot},current_step=1,step_due_at=#{due} WHERE id=#{id}") void plan(Long id,String snapshot,LocalDateTime due);
 @Update("UPDATE crm_approval SET current_step=#{seq},approver_id=#{approver},step_due_at=#{due},last_reminded_at=NULL WHERE id=#{id}") void advance(Long id,int seq,Long approver,LocalDateTime due);
 @Update("UPDATE crm_approval_step SET status=#{status},reviewer_id=#{reviewer},delegation_id=#{delegation},opinion=#{opinion},reviewed_at=NOW() WHERE id=#{id} AND status='待处理'") int decision(Long id,String status,Long reviewer,Long delegation,String opinion);
 @Update("UPDATE crm_approval_step SET status='待处理',started_at=#{started},due_at=#{due} WHERE id=#{id} AND status='待流转'") void start(Long id,LocalDateTime started,LocalDateTime due);
 @Update("UPDATE crm_approval_step SET approver_id=#{employee} WHERE approval_id=#{id} AND sequence_no=#{seq} AND status IN('待处理','待流转')") void assign(Long id,int seq,Long employee);
 @Update("UPDATE crm_approval_step SET status='已终止' WHERE approval_id=#{id} AND status IN('待处理','待流转')") void stop(Long id);
 @Select("SELECT d.*,p.name principal_name,e.name delegate_name FROM crm_approval_delegation d JOIN sys_employee p ON p.id=d.principal_id JOIN sys_employee e ON e.id=d.delegate_id ORDER BY d.id DESC") List<Map<String,Object>> delegations();
 @Select("SELECT id FROM sys_employee WHERE id=#{id} FOR UPDATE") Long lockEmployee(Long id);
 @Select("SELECT * FROM crm_approval_delegation WHERE id=#{id} FOR UPDATE") Map<String,Object> lockDelegation(Long id);
 @Insert("INSERT INTO crm_approval_delegation(principal_id,delegate_id,starts_at,ends_at,reason,created_by) VALUES(#{principal},#{delegate},#{start},#{end},#{reason},#{employee})") void delegation(Long principal,Long delegate,LocalDateTime start,LocalDateTime end,String reason,Long employee);
 @Select("SELECT LAST_INSERT_ID()") Long lastId();
 @Update("UPDATE crm_approval_delegation SET enabled=0,revoked_reason=#{reason},revoked_at=NOW() WHERE id=#{id}") void revoke(Long id,String reason);
 @Update("UPDATE crm_approval SET last_reminded_at=NOW() WHERE id=#{id}") void remind(Long id);
 @Insert("INSERT INTO crm_approval_setting_event(category,reference_no,reason,before_json,after_json,operator_id,operator_name) VALUES(#{category},#{ref},#{reason},#{before},#{after},#{employee},(SELECT name FROM sys_employee WHERE id=#{employee}))") void audit(String category,String ref,String reason,String before,String after,Long employee);
 @Select("SELECT * FROM crm_approval_setting_event ORDER BY id DESC LIMIT 200") List<Map<String,Object>> audits();
}
