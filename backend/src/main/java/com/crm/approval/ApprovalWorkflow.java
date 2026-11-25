package com.crm.approval;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@Component @RequiredArgsConstructor
public class ApprovalWorkflow {
 private final ApprovalEngine engine; private final WorkflowMapper db; private final BusinessAccess access; private final DataScope scope; private final DataScopeMapper scopeDb; private final ObjectMapper json;
 public static Long id(Object x){return x instanceof Number n?n.longValue():null;}
 public static String text(Object x){return x==null?"":x.toString();}
 public static BigDecimal money(Object x){return x==null?BigDecimal.ZERO:new BigDecimal(x.toString());}
 public static void check(boolean b,String message){if(!b)throw new BusinessException(message);}
 public static void reason(String s){check(s!=null&&!s.isBlank()&&s.length()<=1000,"请填写1000字以内的申请原因或审批意见");}
 public String encode(Object o){try{return json.writeValueAsString(o);}catch(Exception e){throw new IllegalStateException(e);}}
 public String fingerprint(Map<String,Object> o){try{String s=encode(Arrays.asList(o.get("id"),o.get("owner_id"),o.get("status"),o.get("original_amount"),o.get("payable_amount"),o.get("request_json"),db.logVersion(id(o.get("id")))));return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 public boolean required(Map<String,Object> o){if(o.get("id")!=null&&"草稿".equals(o.get("status"))&&db.active("ORDER_PRICE",id(o.get("id")))!=null)return true;return text(o.get("request_json")).matches("(?s).*\"manualAmount\"\\s*:\\s*(?!null)[0-9].*")||money(o.get("payable_amount")).compareTo(money(o.get("original_amount")).multiply(engine.floor()))<0;}
 private boolean manager(Map<String,Object> e,Long owner){return text(e.get("roles")).contains("ROLE_SALES_MANAGER")&&owner!=null&&scopeDb.managedEmployees(id(e.get("id"))).contains(owner);}
 public List<Map<String,Object>> candidates(String type,Map<String,Object> order,Long applicant){return engine.candidates(engine.firstRole(type),order,applicant,Set.of());}
 public List<Map<String,Object>> candidatesFor(Map<String,Object> a){var used=new HashSet<Long>();for(var n:engine.steps(id(a.get("id"))))if(!Objects.equals(id(n.get("sequence_no")),id(a.get("current_step")))){used.add(id(n.get("approver_id")));if(n.get("reviewer_id")!=null)used.add(id(n.get("reviewer_id")));}return engine.candidates(engine.role(a),db.order(id(a.get("order_id"))),id(a.get("applicant_id")),used);}
 public void stop(Long aid){engine.stop(aid);}
 public Map<String,Object> submit(String type,Map<String,Object> order,Long ref,Long applicant,BigDecimal amount,String why,Long selected){
  reason(why);check(db.active(type,ref)==null,"该业务已有待审批或已通过申请，请先处理或撤回");
  var list=candidates(type,order,applicant);check(!list.isEmpty(),"没有可用且非申请人本人的审批人，请管理员配置在职销售经理、销售总监、财务或其他管理员");Long assigned=selected==null?id(list.get(0).get("id")):selected;check(list.stream().anyMatch(e->Objects.equals(id(e.get("id")),assigned)),"所选审批人不符合角色、部门范围或申请人与审批人分离的要求");
  var a=insert(type,order,ref,applicant,assigned,amount,why);engine.initialize(a,order);return db.lock(id(a.get("id")));
 }
 private Map<String,Object> insert(String type,Map<String,Object> o,Long ref,Long applicant,Long assigned,BigDecimal amount,String why){String label=switch(type){case "ORDER_PRICE"->"订单价格审批";case "PRICE_CHANGE"->"确认订单改价";case "RETURN"->"退货审核";case "RETURN_DIFFERENCE"->"退货差异结案";case "REFUND"->"退款授权";case "CREDIT"->"授信例外审批";default->throw new BusinessException("未知业务审批类型");};Map<String,Object> r=new HashMap<>();r.put("businessType",type);r.put("type",label);r.put("title",o.get("order_no")+" · "+label);r.put("orderId",o.get("id"));r.put("referenceId",ref);r.put("applicantId",applicant);r.put("approverId",assigned);r.put("beforeAmount",o.get("payable_amount"));r.put("requestedAmount",amount);r.put("reason",why.trim());r.put("fingerprint",fingerprint(o));r.put("snapshot",encode(Map.of("orderNo",o.get("order_no"),"customer",o.get("customer_name"),"status",o.get("status"),"original",o.get("original_amount"),"payable",o.get("payable_amount"),"items",List.of("RETURN","REFUND","RETURN_DIFFERENCE").contains(type)?db.returnItems(ref):db.items(id(o.get("id"))))));
  if(type.equals("RETURN_DIFFERENCE")){var snap=engine.object(r.get("snapshot"));snap.put("difference",engine.object(db.returnRow(ref).get("difference_snapshot")));r.put("snapshot",encode(snap));}
  try{db.insert(r);}catch(org.springframework.dao.DuplicateKeyException e){throw new BusinessException("已有进行中的审批，请刷新后查看");}db.event(id(r.get("id")),"提交申请",why,access.employeeId());return db.lock(id(r.get("id")));
 }
 public void business(String type,Map<String,Object> o,Long ref,Long applicant,BigDecimal amount,String why){submit(type,o,ref,applicant,amount,why,null);}
 public boolean readable(Map<String,Object> a){if(!access.allowed("/api/sales-orders","GET"))return false;if(a.get("business_type")==null)return access.admin();var o=db.order(id(a.get("order_id")));if(o==null||!scope.readOrder(id(o.get("owner_id"))))return false;return access.admin()||access.enterpriseOwner()||Objects.equals(id(a.get("applicant_id")),access.employeeId())||Objects.equals(id(a.get("approver_id")),access.employeeId())||Objects.equals(id(a.get("reviewer_id")),access.employeeId())||access.director()||access.roleCodes().contains("ROLE_SALES_MANAGER")||engine.participated(a)||canReview(a);}
 public boolean canReview(Map<String,Object> a){if("RETURN_DIFFERENCE".equals(a.get("business_type"))&&Objects.equals(id(a.get("applicant_id")),access.employeeId()))return false;return access.allowed("/api/sales-orders","GET")&&a.get("business_type")!=null&&engine.authorized(a);}
 public Map<String,Object> lock(Long id){var a=db.lock(id);check(a!=null&&readable(a),"审批不存在或已超出当前数据范围");return a;}
 public boolean decide(Map<String,Object> a,boolean pass,String why){reason(why);check(canReview(a),"没有该审批的处理权限，或代办已失效、不能自审");return engine.decide(a,pass,why);}
 public void executed(Long id,String why){db.status(id,"已执行",access.employeeId(),why);db.event(id,"业务执行",why,access.employeeId());}
 public void invalidate(Long order,String why){for(var a:db.forOrder(order))if(List.of("ORDER_PRICE","PRICE_CHANGE","CREDIT").contains(text(a.get("business_type")))&&List.of("审批中","已通过").contains(text(a.get("status")))){engine.stop(id(a.get("id")));db.status(id(a.get("id")),"已失效",null,why);db.event(id(a.get("id")),"申请失效",why,access.employeeId());}}
 public void requirePrice(Map<String,Object> order){if(!required(order))return;Long oid=id(order.get("id"));var a=db.active("ORDER_PRICE",oid);if(access.admin()&&(a==null||!"已通过".equals(a.get("status"))||!fingerprint(order).equals(a.get("fingerprint")))){override("ORDER_PRICE",order,oid,access.employeeId(),money(order.get("payable_amount")),"管理员确认特殊价格订单；原因及价格明细见订单快照");return;}check(a!=null&&"已通过".equals(a.get("status"))&&fingerprint(order).equals(a.get("fingerprint")),"订单存在人工价格或低于配置折扣门槛，请先提交价格审批；订单修改后须重新审批");executed(id(a.get("id")),"确认订单时使用已批准的价格");}
 public void override(String type,Map<String,Object> o,Long ref,Long applicant,BigDecimal amount,String why){reason(why);var a=db.active(type,ref);if(a!=null){engine.stop(id(a.get("id")));db.status(id(a.get("id")),"已失效",null,"管理员特别处理替代原申请");db.event(id(a.get("id")),"申请失效","管理员特别处理替代原申请",access.employeeId());}a=insert(type,o,ref,applicant,null,amount,why);db.status(id(a.get("id")),"已执行",access.employeeId(),why);db.event(id(a.get("id")),"管理员特别处理",why,access.employeeId());}
 public Map<String,Object> summary(Map<String,Object> a){return a==null?null:Map.of("id",a.get("id"),"status",a.get("status"),"currentStep",a.get("current_step")==null?0:a.get("current_step"),"canView",readable(a));}
 public Map<String,Object> latest(String type,Long ref){return db.latest(type,ref);}
 public boolean returnDecision(Long order,Long rid,boolean pass,String why,Integer expected){var a=db.active("RETURN",rid);check(a!=null,"退货审批关联缺失，请管理员核对");a=lock(id(a.get("id")));check(expected==null||Objects.equals(id(a.get("current_step")),expected.longValue()),"审批已流转，请刷新当前节点后再处理");boolean finished=decide(a,pass,why);if(pass&&finished)executed(id(a.get("id")),"进入待收货，验收后才恢复合格品库存");return finished;}
 public void requireClientStep(String type,Long ref,Integer expected){var a=db.active(type,ref);check(a!=null,"审批已处理，请刷新");if(engine.steps(id(a.get("id"))).size()>1)check(expected!=null,"请刷新页面并提交当前节点编号");}
 public void requireRefund(Map<String,Object> order,Map<String,Object> ret,String why){Long rid=id(ret.get("id"));var a=db.active("REFUND",rid);if(access.admin()&&(a==null||!"已通过".equals(a.get("status"))||money(a.get("requested_amount")).compareTo(money(ret.get("refund_amount")))!=0)){override("REFUND",order,rid,id(ret.get("applicant_id")),money(ret.get("refund_amount")),why);return;}check(a!=null&&"已通过".equals(a.get("status"))&&money(a.get("requested_amount")).compareTo(money(ret.get("refund_amount")))==0,"请先在审批中心完成退款授权，再登记实际结算凭证");executed(id(a.get("id")),"登记实际退款或冲减欠款凭证："+why);}
 public void cancelBusiness(String type,Long ref,String why){var a=db.active(type,ref);check(a!=null&&"审批中".equals(a.get("status")),"申请已处理，请刷新");a=db.lock(id(a.get("id")));check(Objects.equals(id(a.get("applicant_id")),access.employeeId()),"仅申请人可撤回差异结案申请");engine.stop(id(a.get("id")));db.status(id(a.get("id")),"已撤回",null,why);db.event(id(a.get("id")),"申请人撤回",why,access.employeeId());}
}
