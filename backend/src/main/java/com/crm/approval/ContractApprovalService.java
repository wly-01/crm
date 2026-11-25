package com.crm.approval;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import static com.crm.approval.ApprovalWorkflow.*;

@Service @RequiredArgsConstructor
public class ContractApprovalService {
 private final ContractApprovalMapper db;private final ApprovalEngine engine;private final BusinessAccess access;private final DataScope scope;
 private void why(String v){check(v!=null&&!v.isBlank()&&v.length()<=500,"请填写500字以内原因或审批意见");}
 private boolean read(Map<String,Object> c){return c!=null&&scope.readOrder(id(c.get("owner_id")));}
 private void write(Map<String,Object> c){check(read(c)&&scope.writeOrder(id(c.get("owner_id"))),"合同不存在或无维护权限");}
 public String fingerprint(Map<String,Object> c){
  var m=new LinkedHashMap<String,Object>();for(String k:List.of("contract_no","customer_id","amount","owner_id","sign_date"))m.put(k,c.get(k));
  m.put("attachments",db.attachments(id(c.get("id"))).stream().map(a->List.of(a.get("id"),a.get("sha256"))).toList());
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(engine.encode(m).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}
 }
 public void created(Long id){db.initialize(id);}
 public String state(Long id){var s=db.state(id);if(s!=null&&"已通过".equals(s.get("status"))&&!approved(id))return "待重新审批";return s==null?"历史合同（沿用原流程）":text(s.get("status"));}
 public boolean approved(Long id){var s=db.state(id);if(s==null)return true;var c=db.contract(id);return "已通过".equals(s.get("status"))&&Objects.equals(s.get("approved_fingerprint"),fingerprint(c));}
 public void requireApproved(Long id){check(approved(id),"合同尚未审批通过或重要信息已变更，请先完成合同审批");}
 public void requireExecutable(Long id){if(db.state(id)==null)return;requireApproved(id);var c=db.contract(id);check("执行中".equals(c.get("status"))&&!text(c.get("sign_date")).isBlank(),"合同审批通过后，请登记签署日期并将合同设为执行中");}
 public void updated(Long id,Map<String,Object> old){if(db.state(id)!=null&&!fingerprint(old).equals(fingerprint(db.contract(id)))){db.invalidate(id);db.writeState(id,"未提交",null);db.resetExecution(id);}}
 public void checkDelete(Long id){check(db.history(id)==0,"合同已有审批记录，请终止并保留档案");db.deleteState(id);}
 public record Submission(String reason){}
 @Transactional public Map<String,Object> submit(Long cid,String reason){
  why(reason);var c=db.lockContract(cid);write(c);check(!List.of("已终止","已完成").contains(c.get("status")),"已终止或完成的合同不能提交");
  var state=db.state(cid);if(state==null){db.initialize(cid);state=db.state(cid);}
  check(!"审批中".equals(state.get("status")),"合同已有进行中的审批");check(!approved(cid),"当前合同已审批通过，无需重复提交");
  var rule=engine.rule("CONTRACT");var nodes=new ArrayList<Map<String,Object>>();var used=new HashSet<Long>();var context=Map.<String,Object>of("owner_id",c.get("owner_id"));
  for(var level:engine.levels(rule.get("stages"))){if(!nodes.isEmpty()&&money(c.get("amount")).compareTo(money(level.get("minAmount")))<0)continue;
   String role=text(level.get("role"));var candidates=engine.candidates(role,context,access.employeeId(),used);check(!candidates.isEmpty(),"缺少独立且符合部门范围的合同审批人，请完善人员或规则");var person=candidates.get(0);used.add(id(person.get("id")));
   nodes.add(new LinkedHashMap<>(Map.of("role",role,"approverId",person.get("id"),"approverName",person.get("name"),"status",nodes.isEmpty()?"待处理":"待流转")));
  }
  check(!nodes.isEmpty(),"合同审批规则没有有效节点");var row=new HashMap<String,Object>();row.put("contract",cid);row.put("applicant",access.employeeId());row.put("steps",engine.encode(nodes));row.put("fingerprint",fingerprint(c));var snapshot=new LinkedHashMap<>(c);snapshot.put("submitted_attachments",db.attachments(cid));row.put("snapshot",engine.encode(snapshot));row.put("rule",engine.encode(rule));row.put("reason",reason.trim());db.insert(row);db.writeState(cid,"审批中",null);return detail(id(row.get("id")));
 }
 private List<Map<String,Object>> nodes(Map<String,Object> a){return engine.levels(a.get("steps"));}
 private boolean canReview(Map<String,Object> a){
  if(!"审批中".equals(a.get("status"))||Objects.equals(id(a.get("applicant_id")),access.employeeId()))return false;
  var c=db.contract(id(a.get("contract_id")));if(!read(c))return false;
  var nodes=nodes(a);int index=((Number)a.get("current_step")).intValue()-1;if(index<0||index>=nodes.size())return false;
  var node=nodes.get(index);if(!Objects.equals(id(node.get("approverId")),access.employeeId()))return false;
  var excluded=new HashSet<Long>();nodes.forEach(n->{if(n.get("reviewerId")!=null)excluded.add(id(n.get("reviewerId")));});
  return engine.candidates(text(node.get("role")),Map.of("owner_id",c.get("owner_id")),id(a.get("applicant_id")),excluded).stream().anyMatch(e->Objects.equals(id(e.get("id")),access.employeeId()));
 }
 private Map<String,Object> decorate(Map<String,Object> a){var out=new HashMap<>(a);out.put("steps",nodes(a));var rule=engine.object(a.get("rule_snapshot"));var start=ApprovalEngine.time(a.get("updated_at"));if(start!=null){var due=start.plusHours(money(rule.get("reminder_hours")).longValue());out.put("deadline",due);out.put("overdue",java.time.LocalDateTime.now().isAfter(due));}out.put("canReview",canReview(a));out.put("canWithdraw","审批中".equals(a.get("status"))&&Objects.equals(id(a.get("applicant_id")),access.employeeId()));return out;}
 public Map<String,Object> detail(Long aid){var a=db.list().stream().filter(v->Objects.equals(id(v.get("id")),aid)).findFirst().orElse(null);check(a!=null&&read(db.contract(id(a.get("contract_id")))),"合同审批不存在或无查看权限");return decorate(a);}
 public List<Map<String,Object>> list(String tab,Long cid){return db.list().stream().filter(a->cid==null||Objects.equals(cid,id(a.get("contract_id")))).filter(a->read(db.contract(id(a.get("contract_id"))))).filter(a->switch(tab==null?"todo":tab){case "todo"->canReview(a);case "mine"->Objects.equals(id(a.get("applicant_id")),access.employeeId());case "done"->nodes(a).stream().anyMatch(n->Objects.equals(id(n.get("reviewerId")),access.employeeId()));default->cid!=null||access.admin()||access.enterpriseOwner()||access.director()||access.roleCodes().contains("ROLE_SALES_MANAGER");}).map(this::decorate).toList();}
 public record Decision(boolean pass,String reason,int expectedStep){}
 @Transactional public Map<String,Object> review(Long aid,Decision decision){
  why(decision.reason());var initial=db.get(aid);check(initial!=null,"合同审批不存在");var c=db.lockContract(id(initial.get("contract_id")));var a=db.lock(aid);check(canReview(a),"没有当前合同节点审批权限，不能自审或重复审批");
  int step=((Number)a.get("current_step")).intValue();check(step==decision.expectedStep(),"审批节点已变化，请刷新后处理");
  if(!Objects.equals(a.get("fingerprint"),fingerprint(c))){db.update(aid,"已失效",engine.encode(nodes(a)),step);db.writeState(id(a.get("contract_id")),"未提交",null);return detail(aid);}
  var nodes=nodes(a);var node=nodes.get(step-1);node.put("status",decision.pass()?"已通过":"已驳回");node.put("reviewerId",access.employeeId());node.put("reviewerName",node.get("approverName"));node.put("opinion",decision.reason().trim());node.put("reviewedAt",java.time.LocalDateTime.now().toString());
  String status=!decision.pass()?"已驳回":step==nodes.size()?"已通过":"审批中";
  if(status.equals("审批中"))nodes.get(step).put("status","待处理");
  db.update(aid,status,engine.encode(nodes),status.equals("审批中")?step+1:step);db.writeState(id(a.get("contract_id")),status,status.equals("已通过")?fingerprint(c):null);return detail(aid);
 }
 @Transactional public void withdraw(Long aid){var initial=db.get(aid);check(initial!=null,"审批不存在");db.lockContract(id(initial.get("contract_id")));var a=db.lock(aid);check("审批中".equals(a.get("status"))&&Objects.equals(id(a.get("applicant_id")),access.employeeId()),"仅申请人可撤回进行中的合同审批");db.update(aid,"已撤回",engine.encode(nodes(a)),((Number)a.get("current_step")).intValue());db.writeState(id(a.get("contract_id")),"未提交",null);}
}

