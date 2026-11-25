package com.crm.customer;
import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
@Service @RequiredArgsConstructor
public class CustomerWorkspaceService {
 private final CustomerWorkspaceMapper db;private final com.crm.auth.DataScope scope;private final BusinessAccess access;
 private final FollowService followRecords;
 private Long number(Object value){return value==null?null:((Number)value).longValue();}
 private boolean manager(){return access.admin() || access.roleCodes().stream().anyMatch(r->List.of("ROLE_OPERATOR","ROLE_SALES_MANAGER","ROLE_SALES_DIRECTOR").contains(r));}
 private Map<String,Object> customer(Long id){var c=db.customer(id);if(c==null || !scope.readCustomer(number(c.get("owner_id"))))throw new BusinessException("客户不存在或超出数据权限范围");return c;}
 public boolean canWrite(Map<String,Object> c){return scope.writeCustomer(number(c.get("owner_id")));}
 private Map<String,Object> writable(Long id){scope.requireCustomer(id,true);var c=customer(id);if(!canWrite(c) || number(c.get("in_pool"))==1)throw new BusinessException("仅客户负责人或管理人员可维护在跟进客户");return c;}
 public Map<String,Object> detail(Long id){
  var c=customer(id);var orders=db.orders(id).stream().filter(o->scope.readOrder(number(o.get("owner_id")))).toList();var confirmed=orders.stream().filter(o->o.get("status").equals("已确认")).toList();
  var amount=confirmed.stream().map(o->(BigDecimal)o.get("net_amount")).reduce(BigDecimal.ZERO,BigDecimal::add);
  var summary=new HashMap<String,Object>();summary.put("confirmedAmount",amount);summary.put("confirmedOrders",confirmed.size());summary.put("draftOrders",orders.stream().filter(o->o.get("status").equals("草稿")).count());summary.put("lastPurchase",confirmed.stream().filter(o->o.get("confirmed_at")!=null).map(o->o.get("confirmed_at").toString()).max(String::compareTo).orElse(null));
  return Map.of("customer",c,"canWrite",canWrite(c) && number(c.get("in_pool"))==0,"summary",summary,"orders",orders,"contacts",db.contacts(id),"follows",db.follows(id),"purchased",db.purchased(id,orders.stream().map(o->number(o.get("id"))).toList()),"plans",db.plans().stream().filter(p->id.equals(number(p.get("customer_id")))).map(this::scopedPlan).toList(),"products",db.products(),"today",LocalDate.now().toString());
 }
 public Map<String,Object> reminders(){
  var today=LocalDate.now();var rows=db.plans().stream().filter(p->Boolean.TRUE.equals(p.get("enabled")) || "1".equals(p.get("enabled").toString())).filter(p->scope.readCustomer(number(p.get("owner_id")))).filter(p->{var c=customer(number(p.get("customer_id")));return number(c.get("in_pool"))==0;}).map(this::scopedPlan).toList();
  return Map.of("today",today.toString(),"reminders",rows,"contacts",db.contactReminders().stream().filter(c->scope.readCustomer(number(c.get("owner_id")))).toList());
 }
 private Map<String,Object> scopedPlan(Map<String,Object> source){var p=new HashMap<>(source);Long cid=number(p.get("customer_id"));var ids=db.orders(cid).stream().filter(o->scope.readOrder(number(o.get("owner_id")))).map(o->number(o.get("id"))).toList();var product=db.purchased(cid,ids).stream().filter(i->Objects.equals(number(i.get("product_id")),number(p.get("product_id")))).findFirst().orElse(null);LocalDate last=product==null || product.get("last_purchase")==null?null:LocalDate.parse(product.get("last_purchase").toString().substring(0,10));LocalDate due=LocalDate.parse(p.get("first_due_date").toString().substring(0,10));if(last!=null && last.plusDays(number(p.get("cycle_days"))).isAfter(due))due=last.plusDays(number(p.get("cycle_days")));if(p.get("snooze_until")!=null){LocalDate snooze=LocalDate.parse(p.get("snooze_until").toString().substring(0,10));if(snooze.isAfter(due))due=snooze;}p.put("last_purchase",last);p.put("due_date",due);return p;}
 public record FollowRequest(String method,String content,LocalDateTime nextContactAt,String contactPerson,LocalDateTime followTime,String result) {
  public FollowRequest(String method,String content,LocalDateTime nextContactAt){this(method,content,nextContactAt,null,null,null);}
 }
 @Transactional public void follow(Long id,FollowRequest r){
  var c=writable(id);
  if(r.method()==null || !List.of("电话沟通","微信沟通","上门拜访","线上会议","邮件沟通").contains(r.method()))throw new BusinessException("请选择跟进方式");
  if(r.content()==null || r.content().isBlank() || r.content().length()>2000)throw new BusinessException("跟进内容不能为空且最多2000字");
  if(r.nextContactAt()!=null && !r.nextContactAt().isAfter(LocalDateTime.now()))throw new BusinessException("下次联系时间必须晚于当前时间");
  followRecords.create(new com.crm.customer.FollowRequest(id,r.method(),r.content(),null,r.contactPerson(),r.followTime(),r.result(),r.nextContactAt()));
 }
 private void insertFollow(Map<String,Object> c,String method,String content,LocalDateTime next){var row=new HashMap<String,Object>();row.put("customerId",c.get("id"));row.put("customerName",c.get("name"));row.put("method",method);row.put("content",content);row.put("ownerId",access.employeeId());row.put("ownerName",db.employeeName(access.employeeId()));row.put("nextContactAt",next);db.follow(row);if(!"提醒调整".equals(method))db.touch(number(c.get("id")));}
 public record PlanRequest(Long productId,Integer cycleDays,LocalDate firstDueDate,boolean enabled,String remark) {}
 @Transactional public Long savePlan(Long customerId,Long id,PlanRequest r){
  writable(customerId);if(id!=null && db.lockPlan(customerId,id)==null)throw new BusinessException("复购计划不存在");
  if(r.productId()==null || db.products().stream().noneMatch(p->r.productId().equals(number(p.get("id")))))throw new BusinessException("请选择在售产品");
  if(r.cycleDays()==null || r.cycleDays()<1 || r.cycleDays()>730 || r.firstDueDate()==null)throw new BusinessException("请输入1至730天的采购周期和首次提醒日期");
  if(r.remark()!=null && r.remark().length()>500)throw new BusinessException("备注最多500字");
  var row=new HashMap<String,Object>();row.put("id",id);row.put("customerId",customerId);row.put("productId",r.productId());row.put("cycleDays",r.cycleDays());row.put("firstDueDate",r.firstDueDate());row.put("enabled",r.enabled());row.put("remark",r.remark()==null?"":r.remark());row.put("createdBy",access.employeeId());
  if(db.duplicates(row)>0)throw new BusinessException("该客户的此产品已有复购计划，请编辑已有计划");if(id==null)db.insertPlan(row);else db.updatePlan(row);return number(row.get("id"));
 }
 @Transactional public void snooze(Long customerId,Long id,LocalDate date,String reason){var c=writable(customerId);if(db.lockPlan(customerId,id)==null)throw new BusinessException("复购计划不存在");if(date==null || !date.isAfter(LocalDate.now()) || reason==null || reason.isBlank() || reason.length()>500)throw new BusinessException("请选择未来日期并填写500字以内的延期原因");db.snooze(id,date);insertFollow(c,"提醒调整","复购提醒延期至"+date+"；原因："+reason,null);}
 @Transactional public void deletePlan(Long customerId,Long id){writable(customerId);if(db.lockPlan(customerId,id)==null)throw new BusinessException("复购计划不存在");db.deletePlan(id);}
}
