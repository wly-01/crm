package com.crm.approval;
import com.crm.auth.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static com.crm.approval.ApprovalWorkflow.*;

@Component @RequiredArgsConstructor
public class ApprovalEngine {
 private final ApprovalStageMapper stage;private final WorkflowMapper db;private final BusinessAccess access;private final DataScope scope;private final DataScopeMapper scopes;private final AuthMapper auth;private final ObjectMapper json;
 public String encode(Object o){try{return json.writeValueAsString(o);}catch(Exception e){throw new IllegalStateException(e);}}
 @SuppressWarnings("unchecked") public Map<String,Object> object(Object s){try{return s instanceof Map<?,?>?(Map<String,Object>)s:json.readValue(s.toString(),Map.class);}catch(Exception e){throw new IllegalStateException("审批规则快照无法读取",e);}}
 @SuppressWarnings("unchecked") public List<Map<String,Object>> levels(Object s){try{return s instanceof List<?>?(List<Map<String,Object>>)s:json.readValue(s.toString(),List.class);}catch(Exception e){throw new IllegalStateException("审批节点配置无法读取",e);}}
 public static LocalDateTime time(Object o){return o==null?null:LocalDateTime.parse(o.toString().replace(' ','T'));}
 public Map<String,Object> rule(String type){var r=stage.rule(type);check(r!=null,"审批规则未配置，请联系管理员");return r;}
 public BigDecimal floor(){return money(rule("ORDER_PRICE").get("discount_floor"));}
 public String firstRole(String type){return text(levels(rule(type).get("stages")).get(0).get("role"));}
 private boolean menu(Long employee,String prefix){return auth.findPermissionCodesByEmployeeId(employee).stream().anyMatch(c->c.equals(prefix)||c.startsWith(prefix+":"));}
 private boolean eligible(Map<String,Object> e,String role,Map<String,Object> order){
  String roles=text(e.get("roles"));Long eid=id(e.get("id")),owner=id(order.get("owner_id"));if(roles.contains("ROLE_ADMIN"))return true;
  if(!menu(eid,"order")||!menu(eid,"approval"))return false;
  boolean manages=owner!=null&&scopes.managedEmployees(eid).contains(owner);
  if(role.equals("OWNER"))return roles.contains("ROLE_ENTERPRISE_OWNER");
  if(role.equals("DIRECTOR"))return roles.contains("ROLE_SALES_DIRECTOR");
  if(roles.contains("ROLE_SALES_MANAGER")&&!roles.contains("ROLE_SALES_DIRECTOR")&&!manages)return false;
  return role.equals("MANAGER")?roles.contains("ROLE_SALES_MANAGER")&&manages:role.equals("FINANCE")&&roles.contains("ROLE_FINANCE");
 }
 public List<Map<String,Object>> candidates(String role,Map<String,Object> order,Long applicant,Set<Long> excluded){var all=db.employees();Long department=all.stream().filter(e->Objects.equals(id(e.get("id")),id(order.get("owner_id")))).map(e->id(e.get("department_id"))).filter(Objects::nonNull).findFirst().orElse(null);Long manager=db.departments().stream().filter(d->Objects.equals(id(d.get("id")),department)).map(d->id(d.get("manager_id"))).filter(Objects::nonNull).findFirst().orElse(null);return all.stream().filter(e->!Objects.equals(id(e.get("id")),applicant)&&!excluded.contains(id(e.get("id")))&&eligible(e,role,order)).sorted(Comparator.comparingInt(e->text(e.get("roles")).contains("ROLE_ADMIN")?2:Objects.equals(id(e.get("id")),manager)?0:1)).toList();}
 public String role(Map<String,Object> a){var nodes=stage.steps(id(a.get("id")));return nodes.stream().filter(s->Objects.equals(id(s.get("sequence_no")),id(a.get("current_step")))).map(s->text(s.get("role_code"))).findFirst().orElse(text(a.get("business_type")).equals("REFUND")?"FINANCE":"MANAGER");}
 public boolean hasPlan(Map<String,Object> a){return a.get("rule_snapshot")!=null;}
 public List<Map<String,Object>> steps(Long aid){return stage.steps(aid);}
 public boolean participated(Map<String,Object> a){return stage.steps(id(a.get("id"))).stream().anyMatch(s->Objects.equals(id(s.get("reviewer_id")),access.employeeId())||Objects.equals(id(s.get("approver_id")),access.employeeId()));}
 private boolean liveEmployee(Long eid,String role,Map<String,Object> o){return db.employees().stream().anyMatch(e->Objects.equals(id(e.get("id")),eid)&&eligible(e,role,o));}
 public Long delegation(Map<String,Object> a){Long principal=id(a.get("approver_id"));if(principal==null||Objects.equals(principal,access.employeeId())||Objects.equals(id(a.get("applicant_id")),access.employeeId()))return null;var o=db.order(id(a.get("order_id")));String role=role(a);if(!liveEmployee(principal,role,o)||!liveEmployee(access.employeeId(),role,o))return null;var now=LocalDateTime.now();return stage.delegations().stream().filter(d->Objects.equals(id(d.get("principal_id")),principal)&&Objects.equals(id(d.get("delegate_id")),access.employeeId())&&money(d.get("enabled")).intValue()==1&&!now.isBefore(time(d.get("starts_at")))&&now.isBefore(time(d.get("ends_at")))).map(d->id(d.get("id"))).findFirst().orElse(null);}
 public boolean authorized(Map<String,Object> a){if(!"审批中".equals(a.get("status")))return false;var o=db.order(id(a.get("order_id")));if(o==null||!scope.readOrder(id(o.get("owner_id"))))return false;if("CREDIT".equals(a.get("business_type"))&&(Objects.equals(id(a.get("applicant_id")),access.employeeId())||stage.steps(id(a.get("id"))).stream().anyMatch(s->"已通过".equals(s.get("status"))&&Objects.equals(id(s.get("reviewer_id")),access.employeeId()))))return false;if(access.admin())return true;if(Objects.equals(id(a.get("applicant_id")),access.employeeId())||stage.steps(id(a.get("id"))).stream().anyMatch(s->"已通过".equals(s.get("status"))&&Objects.equals(id(s.get("reviewer_id")),access.employeeId())))return false;String role=role(a);return liveEmployee(access.employeeId(),role,o)&&(a.get("approver_id")==null||Objects.equals(id(a.get("approver_id")),access.employeeId())||delegation(a)!=null);}
 public void initialize(Map<String,Object> a,Map<String,Object> order){var r=new HashMap<>(rule(text(a.get("business_type"))));BigDecimal basis=text(a.get("business_type")).equals("PRICE_CHANGE")?money(a.get("before_amount")).subtract(money(a.get("requested_amount"))).abs():money(a.get("requested_amount"));var selected=levels(r.get("stages")).stream().filter(l->basis.compareTo(money(l.get("minAmount")))>=0).toList();check(!selected.isEmpty(),"审批流程没有适用节点");r.put("selectedStages",selected);r.put("amountBasis",basis);var used=new HashSet<Long>();var assignments=new ArrayList<Long>();
  for(int i=0;i<selected.size();i++){String role=text(selected.get(i).get("role"));var available=candidates(role,order,id(a.get("applicant_id")),used);check(!available.isEmpty(),"第"+(i+1)+"级审批缺少独立且符合范围的在职审批人，请管理员完善人员或规则");Long assigned=i==0?id(a.get("approver_id")):id(available.get(0).get("id"));check(available.stream().anyMatch(e->Objects.equals(id(e.get("id")),assigned)),"指定的审批人与规则首节点不符");used.add(assigned);assignments.add(assigned);}
  Long aid=id(a.get("id"));var now=LocalDateTime.now();var due=now.plusHours(id(r.get("reminder_hours")));
  for(int i=0;i<selected.size();i++)stage.insertStep(aid,i+1,text(selected.get(i).get("role")),assignments.get(i),i==0?"待处理":"待流转",i==0?now:null,i==0?due:null);
  stage.plan(aid,encode(r),due);db.event(aid,"流程确定","按规则版本"+r.get("revision")+"冻结"+selected.size()+"级流程；本次审批金额口径："+basis,access.employeeId());
 }
 public boolean decide(Map<String,Object> a,boolean pass,String why){Long aid=id(a.get("id"));check(authorized(a),"没有当前节点审批权限，代办已失效或不能自审");Long delegation=delegation(a);if(!access.admin()&&a.get("approver_id")!=null&&!Objects.equals(id(a.get("approver_id")),access.employeeId())){check(delegation!=null,"代办已到期或撤销");var grant=stage.lockDelegation(delegation);var now=LocalDateTime.now();check(grant!=null&&money(grant.get("enabled")).intValue()==1&&!now.isBefore(time(grant.get("starts_at")))&&now.isBefore(time(grant.get("ends_at"))),"代办已到期或撤销");}String note=(access.admin()?"管理员处理：":"")+(delegation!=null?"代员工#"+a.get("approver_id")+"处理：":"")+why.trim();
  if(!hasPlan(a)){if(a.get("approver_id")==null)db.assign(aid,access.employeeId());db.status(aid,pass?"已通过":"已驳回",access.employeeId(),note);db.event(aid,pass?"审批通过":"审批驳回",note,access.employeeId());return true;}
  int seq=id(a.get("current_step")).intValue();var node=stage.lockStep(aid,seq);check(node!=null&&"待处理".equals(node.get("status")),"该节点已处理，请刷新");check(stage.decision(id(node.get("id")),pass?"已通过":"已驳回",access.employeeId(),delegation,note)==1,"节点已处理，请勿重复提交");db.event(aid,"第"+seq+"级"+(pass?"通过":"驳回"),note,access.employeeId());
  if(!pass){stage.stop(aid);db.status(aid,"已驳回",access.employeeId(),note);return true;}
  var next=stage.steps(aid).stream().filter(n->id(n.get("sequence_no"))==seq+1).findFirst().orElse(null);
  if(next==null){db.status(aid,"已通过",access.employeeId(),note);return true;}
  var order=db.order(id(a.get("order_id")));var exclude=new HashSet<Long>();for(var done:stage.steps(aid))if("已通过".equals(done.get("status"))){if(!access.admin()||!Objects.equals(id(done.get("reviewer_id")),access.employeeId()))exclude.add(id(done.get("reviewer_id")));exclude.add(id(done.get("approver_id")));}
  var available=candidates(text(next.get("role_code")),order,id(a.get("applicant_id")),exclude);Long nextEmployee=id(next.get("approver_id"));check(available.stream().anyMatch(e->Objects.equals(id(e.get("id")),nextEmployee)),"下一级审批人已离职、权限变化或与已处理人员重复，请管理员调整待流转节点");var now=LocalDateTime.now();var due=now.plusHours(id(object(a.get("rule_snapshot")).get("reminder_hours")));stage.start(id(next.get("id")),now,due);stage.advance(aid,seq+1,nextEmployee,due);db.event(aid,"流转到第"+(seq+1)+"级","本级通过，业务保持原状态，等待下一节点",access.employeeId());return false;
 }
 public void stop(Long aid){stage.stop(aid);}
 public void decorate(Map<String,Object> a){var deadline=a.get("step_due_at")==null?time(a.get("created_at")).plusHours(48):time(a.get("step_due_at"));boolean pending=a.get("business_type")!=null&&"审批中".equals(a.get("status"));int hours=hasPlan(a)?id(object(a.get("rule_snapshot")).get("escalation_hours")).intValue():96;int reminder=hasPlan(a)?id(object(a.get("rule_snapshot")).get("reminder_hours")).intValue():48;a.put("deadline",deadline);a.put("overdue",pending&&LocalDateTime.now().isAfter(deadline));a.put("escalated",pending&&LocalDateTime.now().isAfter(deadline.plusHours(hours-reminder)));a.put("delegated",pending&&delegation(a)!=null);a.put("reminded",a.get("last_reminded_at")!=null);a.put("stageLabel",hasPlan(a)?"第"+a.get("current_step")+"级":"原单级流程");a.put("canRemind",pending&&(access.admin()||Objects.equals(id(a.get("applicant_id")),access.employeeId()))&&(a.get("last_reminded_at")==null||time(a.get("last_reminded_at")).isBefore(LocalDateTime.now().minusHours(1))));}
 public void assign(Map<String,Object> a,Long employee){Long aid=id(a.get("id"));if(hasPlan(a))stage.assign(aid,id(a.get("current_step")).intValue(),employee);db.assign(aid,employee);}
}
