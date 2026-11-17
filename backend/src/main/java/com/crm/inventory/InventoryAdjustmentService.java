package com.crm.inventory;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.approval.WorkflowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service @RequiredArgsConstructor
public class InventoryAdjustmentService {
 private final InventoryAdjustmentMapper db; private final InventoryMapper stock; private final BusinessAccess access; private final WorkflowMapper employees; private final AuthMapper auth;
 private static Long id(Object value){return value==null?null:((Number)value).longValue();}
 private static void check(boolean valid,String reason){if(!valid)throw new BusinessException(reason);}
 private void reason(String s){check(s!=null&&!s.isBlank()&&s.length()<=450,"请填写450字以内的原因或审核意见");}
 public boolean canSubmit(){return access.admin()||access.roleCodes().contains("ROLE_PRODUCT_ADMIN");}
 private boolean eligible(Map<String,Object> person){Long eid=id(person.get("id"));String roles=person.get("roles").toString();return roles.contains("ROLE_ADMIN")||roles.contains("ROLE_SALES_DIRECTOR")&&auth.findPermissionCodesByEmployeeId(eid).stream().anyMatch(c->c.equals("approval")||c.equals("approval:list"));}
 public boolean canReview(Map<String,Object> row){return "待审批".equals(row.get("status"))&&!Objects.equals(id(row.get("applicant_id")),access.employeeId())&&(access.admin()||Objects.equals(id(row.get("approver_id")),access.employeeId())&&access.director()&&access.allowed("/api/approvals","GET"));}
 private boolean visible(Map<String,Object> row){return canSubmit()||access.director()||Objects.equals(id(row.get("applicant_id")),access.employeeId());}
 public List<Map<String,Object>> list(){return db.list().stream().filter(this::visible).map(r->{Map<String,Object> m=new HashMap<>(r);m.put("canReview",canReview(r));m.put("canWithdraw","待审批".equals(r.get("status"))&&Objects.equals(id(r.get("applicant_id")),access.employeeId()));return m;}).toList();}
 public Map<String,Object> detail(Long aid){var row=list().stream().filter(r->Objects.equals(id(r.get("id")),aid)).findFirst().orElseThrow(()->new BusinessException("库存申请不存在或无查看权限"));row.put("events",db.events(aid));return row;}
 public record Request(Long productId,String action,Integer quantity,String reason,String requestKey){}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> submit(Request r){
  check(canSubmit(),"仅商品管理员或系统管理员可提交库存申请");reason(r.reason());check(r.requestKey()!=null&&r.requestKey().matches("[a-zA-Z0-9-]{16,64}"),"请重新打开申请窗口");check(List.of("盘点","报损","调整").contains(r.action()==null?"":r.action()),"库存申请类型不正确");check(r.productId()!=null,"请选择产品");var p=stock.lockProduct(r.productId());check(p!=null,"产品不存在");check(db.pending(r.productId())==0,"该产品已有待审批申请，请先处理或撤回");check(r.quantity()!=null&&Math.abs((long)r.quantity())<=100000000,"数量超出范围");Integer before=p.get("stock")==null?null:((Number)p.get("stock")).intValue();long after;
  if(r.action().equals("盘点")){check(r.quantity()>=0,"实盘总量不能为负数");after=r.quantity();check(!Objects.equals(before,r.quantity()),"实盘与账面一致，无需调整");}
  else{check(before!=null,"尚未登记库存，请先提交盘点");check(r.action().equals("报损")?r.quantity()>0:r.quantity()!=0,"报损数量须大于0，调整数量不能为0");after=(long)before+(r.action().equals("报损")?-r.quantity():r.quantity());}
  int reserved=((Number)p.get("reserved_stock")).intValue();check(after>=reserved&&after<=Integer.MAX_VALUE,"调整后实物库存不能低于订单占用，且不能超过上限");
  var reviewer=employees.employees().stream().filter(e->!Objects.equals(id(e.get("id")),access.employeeId())&&eligible(e)).sorted(Comparator.comparingInt(e->e.get("roles").toString().contains("ROLE_SALES_DIRECTOR")?0:1)).findFirst().orElseThrow(()->new BusinessException("请先配置独立的在职销售总监或系统管理员审核"));
  var row=new HashMap<String,Object>();row.put("key",r.requestKey());row.put("product",r.productId());row.put("name",p.get("name"));row.put("action",r.action());row.put("before",before);row.put("after",after);row.put("reserved",reserved);row.put("version",db.version(r.productId()));row.put("quantity",r.quantity());row.put("reason",r.reason().trim());row.put("applicant",access.employeeId());row.put("approver",reviewer.get("id"));row.put("approverName",reviewer.get("name"));
  try{db.insert(row);}catch(org.springframework.dao.DuplicateKeyException ex){throw new BusinessException("该申请已提交，请刷新查看");}Long aid=id(row.get("id"));db.event(aid,"提交申请",r.reason().trim(),access.employeeId());return detail(aid);
 }
 public record Decision(boolean pass,String reason){}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> review(Long aid,Decision r){reason(r.reason());var source=db.get(aid);check(source!=null,"申请不存在");var p=stock.lockProduct(id(source.get("product_id")));var row=db.lock(aid);check(canReview(row),"仅指定审批人或管理员可审核，且不能审核本人申请");check(employees.employees().stream().anyMatch(e->Objects.equals(id(e.get("id")),access.employeeId())&&eligible(e)),"审批角色已失效");
  if(!r.pass()){db.finish(aid,"已驳回",access.employeeId(),r.reason().trim());db.event(aid,"驳回",r.reason().trim(),access.employeeId());return detail(aid);}
  boolean current=p!=null&&Objects.equals(id(p.get("stock")),id(row.get("stock_before")))&&Objects.equals(id(p.get("reserved_stock")),id(row.get("reserved_before")))&&Objects.equals(db.version(id(row.get("product_id"))),id(row.get("log_version")));
  if(!current){db.finish(aid,"已失效",access.employeeId(),"库存或占用流水已变化，请重新盘点后提交");db.event(aid,"申请失效","库存或占用流水已变化，未执行原调整",access.employeeId());return detail(aid);}
  check(id(row.get("stock_after"))>=id(p.get("reserved_stock")),"调整后库存低于当前订单占用");check(db.finish(aid,"已执行",access.employeeId(),r.reason().trim())==1,"申请已处理，请刷新");stock.stock(id(row.get("product_id")),((Number)row.get("stock_after")).intValue(),((Number)row.get("reserved_before")).intValue());var movement=new HashMap<>(db.get(aid));movement.put("reason","库存申请#"+aid+"；"+row.get("reason"));db.movement(movement);db.event(aid,"审批通过并执行",r.reason().trim(),access.employeeId());return detail(aid);
 }
 @Transactional public void withdraw(Long aid,String why){reason(why);var row=db.lock(aid);check(row!=null&&"待审批".equals(row.get("status"))&&Objects.equals(id(row.get("applicant_id")),access.employeeId()),"仅申请人可撤回待审批申请");db.finish(aid,"已撤回",access.employeeId(),why.trim());db.event(aid,"撤回",why.trim(),access.employeeId());}
}
