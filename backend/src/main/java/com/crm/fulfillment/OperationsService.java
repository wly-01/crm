package com.crm.fulfillment;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.inventory.*;
import com.crm.returns.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor
public class OperationsService {
 private final com.crm.common.ListPages pages;private final OperationsMapper db; private final BusinessAccess access; private final DataScope scope;
 private final InventoryService inventory; private final ReturnService returns; private final ReturnMapper returnDb;
 public Map<String,Object> page(String kind,int page,int size,String keyword,String status){
  check(List.of("orders","returns","stock","tickets").contains(kind),"列表类型无效");
  if(kind.equals("tickets"))check(support()||access.enterpriseOwner(),"没有售后查看权限");
  var q=pages.query(kind,page,size,keyword,status);q.put("allTickets",access.admin()||access.enterpriseOwner());var out=pages.page(q);
  if(kind.equals("returns"))for(var row:(List<Map<String,Object>>)out.get("items"))row.put("items",returnDb.items(id(row.get("id"))).stream().map(i->{var item=new HashMap<String,Object>();for(String key:List.of("product_id","product_name","quantity","received_quantity","good_quantity"))item.put(key,i.get(key));return item;}).toList());
  out.put("canShip",inventory.canShip());out.put("canWrite",support());out.put("canAssign",access.admin());out.put("agents",kind.equals("tickets")&&access.admin()?db.agents():List.of());return out;
 }
 public List<Map<String,Object>> inventorySummary(){return inventory.products().stream().map(p->{var result=new HashMap<String,Object>();for(String key:List.of("id","name","unit","stock","reserved_stock","available_stock","safety_stock"))result.put(key,p.get(key));return (Map<String,Object>)result;}).toList();}
 static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 static Long id(Object value){return value==null?null:((Number)value).longValue();}
 private void note(String text){check(text!=null&&!text.isBlank()&&text.length()<=1000,"请填写1000字以内的说明");}
 private boolean support(){return access.admin()||access.afterSales();}
 private boolean visible(Map<String,Object> t){return access.admin()||access.enterpriseOwner()||access.afterSales()&&(Objects.equals(id(t.get("assignee_id")),access.employeeId())||Objects.equals(id(t.get("applicant_id")),access.employeeId()));}
 private Map<String,Object> ticket(Long tid,boolean write){var t=db.lockTicket(tid);check(t!=null&&visible(t),"工单不存在或无访问权限");if(write){check(support(),"没有售后处理权限");check(access.admin()||Objects.equals(id(t.get("assignee_id")),access.employeeId()),"仅当前负责人可以处理工单");check(!"已结案".equals(t.get("status")),"已结案工单不能继续修改");}return t;}
 public List<Map<String,Object>> shippingOrders(){return db.orders().stream().filter(o->scope.readOrder(id(o.get("owner_id")))).toList();}
 public Map<String,Object> shippingDetail(Long oid){var o=db.order(oid);check(o!=null&&scope.readOrder(id(o.get("owner_id"))),"订单不存在或无访问权限");var result=new HashMap<>(o);result.remove("owner_id");result.putAll(inventory.fulfillment(oid));return result;}
 public Map<String,Object> shipping(){var inspections=db.inspections().stream().filter(r->{var o=db.order(id(r.get("order_id")));return o!=null&&scope.readOrder(id(o.get("owner_id")));}).map(r->{var x=new HashMap<>(r);x.put("items",returnDb.items(id(r.get("id"))).stream().map(i->Map.of("product_id",i.get("product_id"),"product_name",i.get("product_name"),"quantity",i.get("quantity"),"received_quantity",i.get("received_quantity")==null?0:i.get("received_quantity"),"good_quantity",i.get("good_quantity")==null?0:i.get("good_quantity"))).toList());return x;}).toList();return Map.of("orders",shippingOrders(),"inspections",inspections,"canShip",inventory.canShip());}
 public Map<String,Object> list(){check(support()||access.enterpriseOwner(),"没有售后查看权限");return Map.of("items",db.tickets().stream().filter(this::visible).toList(),"canWrite",support(),"canAssign",access.admin(),"agents",access.admin()?db.agents():List.of());}
 public List<Map<String,Object>> orderOptions(){check(support(),"没有售后受理权限");return shippingOrders().stream().map(o->Map.<String,Object>of("id",o.get("id"),"order_no",o.get("order_no"),"customer_name",o.get("customer_name"))).toList();}
 public Map<String,Object> detail(Long tid){var t=ticket(tid,false);var result=new HashMap<>(t);result.put("events",db.events(tid));Long oid=id(t.get("order_id"));result.put("returnOptions",returnDb.options(oid));var history=db.linkedReturns(tid);for(var row:history){row.put("items",returnDb.items(id(row.get("id"))));row.put("events",returnDb.events(id(row.get("id"))));}result.put("returns",history);result.put("canApplyReturn",canProcess(t)&&retryableReturn(t));result.put("canProcess",support()&&(access.admin()||Objects.equals(id(t.get("assignee_id")),access.employeeId()))&&!"已结案".equals(t.get("status")));return result;}
 private boolean canProcess(Map<String,Object> t){return support()&&(access.admin()||Objects.equals(id(t.get("assignee_id")),access.employeeId()))&&!"已结案".equals(t.get("status"));}
 private boolean retryableReturn(Map<String,Object> t){if(t.get("return_id")==null)return true;return returnDb.list(id(t.get("order_id"))).stream().anyMatch(r->Objects.equals(id(r.get("id")),id(t.get("return_id")))&&"已驳回".equals(r.get("status")));}
 private void requireNewReturn(Map<String,Object> t){check(retryableReturn(t),"工单已有进行中或已完成的退货，不能重复申请");}
 public record NewTicket(Long orderId,String type,String description,Long assigneeId,String requestKey){}
 @Transactional public Long create(NewTicket r){check(support(),"没有售后受理权限");note(r.description());check(List.of("咨询","质量问题","物流问题","退货退款","其他").contains(r.type()==null?"":r.type()),"请选择售后类型");check(r.requestKey()!=null&&r.requestKey().matches("[a-zA-Z0-9-]{16,64}"),"请求标识无效");var existing=db.byRequest(r.requestKey());if(existing!=null){ticket(existing,false);return existing;}var o=db.order(r.orderId());check(o!=null&&"已确认".equals(o.get("status"))&&scope.readOrder(id(o.get("owner_id"))),"请选择可访问的已确认订单");Long assignee=access.admin()?r.assigneeId():access.employeeId();check(assignee!=null&&db.agents().stream().anyMatch(a->Objects.equals(id(a.get("id")),assignee)),"请选择正常在职的售后人员");var row=new HashMap<String,Object>();row.put("ticketNo","AS"+UUID.randomUUID().toString().replace("-",""));row.put("requestKey",r.requestKey());row.put("orderId",r.orderId());row.put("type",r.type());row.put("description",r.description().trim());row.put("applicant",access.employeeId());row.put("assignee",assignee);db.insert(row);Long tid=id(row.get("id"));db.event(tid,"创建工单",r.description().trim(),access.employeeId());return tid;}
 public record Progress(String status,String note){}
 @Transactional public void progress(Long tid,Progress r){var t=ticket(tid,true);note(r.note());String current=t.get("status").toString();check((current.equals("待受理")&&"处理中".equals(r.status()))||(current.equals("处理中")&&List.of("处理中","待客户确认").contains(r.status()))||(current.equals("待客户确认")&&List.of("处理中","已结案").contains(r.status())),"工单状态已变化或不允许该操作");if("已结案".equals(r.status())&&t.get("return_id")!=null)check(returnDb.list(id(t.get("order_id"))).stream().anyMatch(v->Objects.equals(id(v.get("id")),id(t.get("return_id")))&&List.of("已退款","已完成","已驳回").contains(v.get("status"))),"关联退货尚未完成结算，不能结案");db.update(tid,r.status(),r.note().trim());db.event(tid,r.status(),r.note().trim(),access.employeeId());}
 public record Assignment(Long employeeId,String note){}
 @Transactional public void assign(Long tid,Assignment r){check(access.admin(),"仅管理员可以分配工单");ticket(tid,true);note(r.note());check(db.agents().stream().anyMatch(a->Objects.equals(id(a.get("id")),r.employeeId())),"负责人必须为正常在职售后人员");db.assign(tid,r.employeeId());db.event(tid,"转派工单",r.note().trim()+"；负责人ID："+r.employeeId(),access.employeeId());}
 @Transactional public Map<String,Object> previewReturn(Long tid,ReturnService.Application r){var t=ticket(tid,true);requireNewReturn(t);return returns.preview(id(t.get("order_id")),r);}
 @Transactional public void applyReturn(Long tid,ReturnService.Application r){var t=ticket(tid,true);requireNewReturn(t);returns.apply(id(t.get("order_id")),r);Long rid=returnDb.list(id(t.get("order_id"))).stream().filter(x->r.requestKey().equals(x.get("request_key"))).map(x->id(x.get("id"))).findFirst().orElseThrow();db.returnLink(tid,rid);db.linkReturn(tid,rid);db.event(tid,t.get("return_id")==null?"发起退货":"重新提交退货","关联退货单ID："+rid+(t.get("return_id")==null?"":"；原驳回退货单ID："+t.get("return_id"))+"；"+r.reason(),access.employeeId());}
 public Map<String,Object> differenceInfo(Long tid){var t=ticket(tid,false);check(t.get("return_id")!=null,"工单尚未关联退货申请");var info=returns.differenceInfo(id(t.get("order_id")),id(t.get("return_id")));if(!canProcess(t)){info.put("canRequest",false);info.put("canWithdraw",false);}return info;}
 @Transactional public void requestDifference(Long tid,ReturnService.DifferenceRequest r){var t=ticket(tid,true);check(t.get("return_id")!=null,"尚未关联退货申请");returns.requestDifference(id(t.get("order_id")),id(t.get("return_id")),r);db.event(tid,"申请退货差异结案",r.reason(),access.employeeId());}
 @Transactional public void withdrawDifference(Long tid,String reason){var t=ticket(tid,true);check(t.get("return_id")!=null,"尚未关联退货申请");returns.withdrawDifference(id(t.get("order_id")),id(t.get("return_id")),reason);db.event(tid,"撤回退货差异结案",reason,access.employeeId());}
}
