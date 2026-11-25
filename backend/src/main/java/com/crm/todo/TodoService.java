package com.crm.todo;
import com.crm.auth.BusinessAccess;
import com.crm.account.AccountService;
import com.crm.customer.CustomerWorkspaceService;
import com.crm.inventory.InventoryService;
import com.crm.inventory.InventoryMapper;
import com.crm.pricing.PricingService;
import com.crm.returns.ReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class TodoService {
 private final TodoMapper db;
 private final com.crm.quotation.QuotationService quotations;
 private final com.crm.customer.FollowService followRecords;
 private final com.crm.fulfillment.OperationsMapper operations;
 private final com.crm.approval.ContractApprovalService contractApprovals;
 private final com.crm.approval.ApprovalService approvals;
 private final com.crm.approval.ApprovalWorkflow approvalFlow;
 private final BusinessAccess access;
 private final AccountService accounts;
 private final PricingService pricing;
 private final InventoryService inventory;
 private final InventoryMapper stock;
 private final com.crm.inventory.InventoryAdjustmentService adjustments;
 private final ReturnService returns;
 private final CustomerWorkspaceService customers;
 public record Task(String key,String type,String title,String customer,String assignee,LocalDateTime dueAt,String rule,boolean overdue,String path,Map<String,String> query,String action) {}
 private long id(Object v){return ((Number)v).longValue();}
 private LocalDateTime time(Object v){return v==null?null:LocalDateTime.parse(v.toString().replace(' ','T'));}
 private String text(Object value){return value==null?"":value.toString();}
 private boolean module(String path){return access.allowed(path,"GET");}
 private void add(List<Task> rows,String key,String type,String title,String customer,String who,LocalDateTime due,String rule,String path,Map<String,String> query,String action){rows.add(new Task(key,type,title,customer,who,due,rule,due!=null && due.isBefore(LocalDateTime.now()),path,query,action));}
 public Map<String,Object> list(){
  var rows=new ArrayList<Task>();boolean admin=access.admin(),sales=access.sales(),ops=access.canAssignPool();var me=access.employeeId();
  if(module("/api/quotations"))for(var q:quotations.pendingForTodos())if(Boolean.TRUE.equals(q.get("canReview")))add(rows,"quotation:"+q.get("id"),"报价审批",text(q.get("quotation_no"))+" · "+text(q.get("name")),text(q.get("customer_name")),"指定报价审批人",time(q.get("updated_at")).plusHours(48),"报价节点处理提醒，过期不再允许审批","/approval/quotations",Map.of("quotationId",q.get("id").toString()),"查看报价");
  if(module("/api/leads")&&(admin||sales||ops))for(var p:followRecords.plans())if(p.get("lead_id")!=null&&p.get("customer_id")==null)add(rows,"lead-follow:"+p.get("id"),"线索跟进",text(p.get("content")),text(p.get("target_name")),text(p.get("owner_name")),time(p.get("due_at")),"跟进记录中约定的下次跟进日期，执行人随线索负责人更新","/clue/lead",Map.of("leadId",p.get("lead_id").toString()),"记录跟进");
  if(access.afterSales()||admin)for(var t:operations.tickets())if(!"已结案".equals(t.get("status"))&&(admin||Objects.equals(me,((Number)t.get("assignee_id")).longValue())))add(rows,"after-sales:"+t.get("id"),"售后处理",text(t.get("ticket_no"))+" · "+t.get("status"),text(t.get("customer_name")),text(t.get("assignee_name")),time(t.get("created_at")).plusDays(2),"受理后2天提醒，不自动结案","/aftersales",Map.of("ticketId",t.get("id").toString()),"处理工单");
  if(access.warehouse()&&!module("/api/sales-orders")){
   for(var o:operations.orders())if(stock.reservations(id(o.get("id"))).stream().anyMatch(r->id(r.get("quantity"))>id(r.get("shipped_quantity"))))add(rows,"ship:"+o.get("id"),"订单发货",text(o.get("order_no")),text(o.get("customer_name")),"仓储发货人员",time(o.get("confirmed_at"))==null?null:time(o.get("confirmed_at")).plusDays(3),"确认后3天提醒","/fulfillment",Map.of("orderId",o.get("id").toString()),"处理发货");
   for(var r:operations.inspections())add(rows,"return:"+r.get("id"),"退货验收",text(r.get("return_no")),"","仓储发货人员",time(r.get("created_at")).plusDays(7),"退货验收提醒","/fulfillment",Map.of(),"前往验收");
  }
  if(module("/api/leads") && (admin || sales || ops))for(var lead:db.leads()){
   Long lid=id(lead.get("id"));boolean pool=id(lead.get("in_pool"))==1;
   if(pool && ops){LocalDateTime entered=time(lead.get("enter_pool_time"));add(rows,"pool:"+lid,"线索分配",text(lead.get("name")),text(lead.get("company")),"运营人员",entered==null?null:entered.plusDays(1),"入池后1天待分配（提醒规则）","/clue/pool",Map.of("keyword",text(lead.get("name"))),"前往分配");}
   if(!pool && "新线索".equals(lead.get("status")) && (admin || lead.get("owner_id")!=null && id(lead.get("owner_id"))==me))add(rows,"lead:"+lid,"线索联系",text(lead.get("name")),text(lead.get("company")),text(lead.get("owner_name")),time(lead.get("created_at")).plusDays(2),"新线索录入后48小时内首次联系（提醒规则）","/clue/lead",Map.of("keyword",text(lead.get("name"))),"前往跟进");
  }
  if(module("/api/customers") && (admin || sales || ops)){
   var reminders=customers.reminders();for(var c:(List<Map<String,Object>>)reminders.get("contacts"))add(rows,"contact:"+c.get("customer_id"),"客户跟进",text(c.get("content")),text(c.get("customer_name")),text(c.get("owner_name")),time(c.get("next_contact_at")),"已记录的下次联系时间","/customer/detail/"+c.get("customer_id"),Map.of("tab","follows"),"记录跟进");
   for(var p:(List<Map<String,Object>>)reminders.get("reminders"))add(rows,"repurchase:"+p.get("id"),"复购提醒",text(p.get("product_name"))+" · 到期联系确认采购需求",text(p.get("customer_name")),text(p.get("owner_name")),LocalDate.parse(p.get("due_date").toString().substring(0,10)).atTime(23,59,59),"已设置的复购周期或延期日期","/customer/detail/"+p.get("customer_id"),Map.of("tab","plans"),"查看复购计划");
  }
  if(module("/api/sales-orders")){
   var orders=pricing.orders();var visible=new HashSet<Long>();for(var order:orders){Long oid=id(order.get("id"));visible.add(oid);if(inventory.canShip() && "已确认".equals(order.get("status")) && stock.reservations(oid).stream().anyMatch(r->id(r.get("quantity"))>id(r.get("shipped_quantity"))))add(rows,"ship:"+oid,"订单发货",text(order.get("order_no"))+" · 尚有商品待发货",text(order.get("customer_name")),"订单专员 / 产品管理员",time(order.get("confirmed_at")).plusDays(3),"确认后3天仍未完成发货（提醒规则，并非承诺交货期）","/order/sales",Map.of("orderId",oid.toString(),"tab","shipping"),"查看待发商品");}
   for(var r:db.returns()){
    Long oid=id(r.get("order_id"));if(!visible.contains(oid))continue;String status=text(r.get("status")),type,who;int days;
    if(status.equals("待审核") && !module("/api/approvals") && returns.canReview() && (admin || id(r.get("applicant_id"))!=me)){type="退货审核";who="销售经理";days=2;}
    else if(status.equals("待收货") && inventory.canShip()){type="退货验收";who="订单专员 / 产品管理员";days=7;}
    else if(status.equals("待退款") && returns.canRefund() && (admin || "已通过".equals(text(approvalFlow.latest("REFUND",id(r.get("id")))==null?null:approvalFlow.latest("REFUND",id(r.get("id"))).get("status"))))){type="退货结算";who="财务";days=3;}
    else continue;
    LocalDateTime stage=time(r.get("stage_at"));if(stage==null)stage=time(r.get("created_at"));add(rows,"return:"+r.get("id"),type,text(r.get("return_no"))+" · "+type,text(r.get("customer_name")),who,stage.plusDays(days),"当前阶段进入后"+days+"天待处理（提醒规则）","/order/sales",Map.of("orderId",oid.toString(),"tab","returns","returnId",r.get("id").toString()),"前往处理");
   }
   if(accounts.canWrite())for(var a:accounts.list()){
    if(!"已确认".equals(a.get("status")))continue;Long oid=id(a.get("id"));String state=text(a.get("payment_status"));
    if(state.equals("已逾期") || Boolean.TRUE.equals(a.get("due_soon")))add(rows,"collect:"+oid,"应收催款",text(a.get("order_no"))+" · 剩余应收 ¥"+a.get("outstanding_amount"),text(a.get("customer_name")),"财务",LocalDate.parse(a.get("payment_due_date").toString().substring(0,10)).atTime(23,59,59),"订单已约定的收款期限","/order/sales",Map.of("orderId",oid.toString(),"tab","account"),"核对回款");
   }
  }
  if(module("/api/approvals"))for(var a:approvals.list("todo")){Long aid=id(a.get("id"));add(rows,"RETURN".equals(a.get("business_type"))?"return:"+a.get("reference_id"):"approval:"+aid,text(a.get("type")),(Boolean.TRUE.equals(a.get("escalated"))?"【超时升级】":Boolean.TRUE.equals(a.get("reminded"))?"【已催办】":"")+text(a.get("title"))+" · "+text(a.get("stageLabel")),text(a.get("customer_name")),text(a.get("approver_name")),time(a.get("deadline")),"按申请冻结的当前节点时限提醒，不自动批准","/approval",Map.of("approvalId",aid.toString(),"returnId",text(a.get("reference_id"))),"查看并审批");}
  if(module("/api/inventory-adjustments"))for(var a:adjustments.list())if(Boolean.TRUE.equals(a.get("canReview")))add(rows,"inventory-adjustment:"+a.get("id"),"库存调整审批",text(a.get("action"))+" · "+a.get("product_name"),"",text(a.get("approver_name")),time(a.get("created_at")).plusHours(48),"提交后48小时提醒；库存变化后须重新盘点，不自动批准","/approval",Map.of("inventoryId",a.get("id").toString()),"查看库存申请");
  if(module("/api/contract-approvals"))for(var a:contractApprovals.list("todo",null))add(rows,"contract-approval:"+a.get("id"),"合同审批",text(a.get("contract_no")),text(a.get("customer_name")),"指定合同审批人",time(a.get("deadline")),"按合同提交时规则的节点时限提醒，不自动批准","/approval",Map.of("contractApproval","1"),"前往合同审批");
  rows.sort(Comparator.comparing(Task::dueAt,Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(Task::key));
  var counts=new LinkedHashMap<String,Integer>();for(var t:rows)counts.merge(t.type(),1,Integer::sum);
  return Map.of("items",rows,"counts",counts,"total",rows.size(),"overdue",rows.stream().filter(Task::overdue).count(),"today",LocalDate.now(),"followedToday",db.followedToday(me),"rules",List.of("线索池分配：入池后1天","新线索首次联系：录入后48小时","未完成发货：确认后3天","退货审核：进入阶段后2天","退货验收：进入阶段后7天","退货结算：进入阶段后3天","应收和客户跟进：采用实际约定日期"));
 }
}
