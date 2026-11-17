package com.crm.returns;

import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import com.crm.inventory.InventoryMapper;
import com.crm.inventory.InventoryService;
import com.crm.pricing.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class ReturnService {
 private final ReturnMapper db;
 private final com.crm.credit.CreditService credit;
 private final com.crm.approval.ApprovalWorkflow approval;
 private final com.crm.account.AccountService accounts;
 private final PricingService pricing;
 private final InventoryMapper stock;
 private final InventoryService inventory;
 private final BusinessAccess access;
 public record Line(Long productId,Integer quantity) {}
 public record Application(String requestKey,String reason,List<Line> items,BigDecimal expectedAmount) {}
 public record Review(boolean approved,String reason,Integer expectedStep) {public Review(boolean approved,String reason){this(approved,reason,null);}}
 public record InspectionLine(Long productId,Integer goodQuantity) {}
 public record Inspection(String reason,List<InspectionLine> items) {}
 public record Refund(String method,String referenceNo,String reason,BigDecimal cashAmount) { public Refund(String method,String referenceNo,String reason){this(method,referenceNo,reason,null);} }
 private static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 private static long id(Object v){return ((Number)v).longValue();}
 private static int n(Object v){return ((Number)v).intValue();}
 private static BigDecimal money(Object v){return new BigDecimal(v.toString());}
 private void reason(String value){check(value!=null && !value.isBlank() && value.length()<=500,"请填写500字以内的原因或处理说明");}
 public boolean canApply(){return pricing.canOrder();}
 public boolean canReview(){return access.admin() || access.director() || access.roleCodes().contains("ROLE_SALES_MANAGER");}
 public boolean canRefund(){return access.admin() || access.roleCodes().contains("ROLE_FINANCE");}
 private void permission(boolean valid){check(valid,"没有该操作权限");}
 private void readable(Long orderId){pricing.detail(orderId);}
 private Map<String,Object> lockOrder(Long orderId){var o=db.lockOrder(orderId);readable(orderId);check(o!=null && "已确认".equals(o.get("status")),"只有已确认且实际发货的订单可以退货");credit.lockCustomer(o);return o;}
 private Map<String,Object> stage(Long orderId,Long returnId,String expected){lockOrder(orderId);var r=db.lock(orderId,returnId);check(r!=null && expected.equals(r.get("status")),"退货单不存在或状态已变化，请刷新后重试");return r;}
 public Map<String,Object> detail(Long orderId){
  readable(orderId);var records=db.list(orderId);for(var r:records){Long rid=id(r.get("id"));r.put("items",db.items(rid));r.put("events",db.events(rid));r.put("refund",db.refund(rid));r.put("refundApproval",approval.latest("REFUND",rid));r.put("reviewApproval",approval.latest("RETURN",rid));r.put("canReview",r.get("reviewApproval")!=null&&approval.canReview((Map<String,Object>)r.get("reviewApproval")));r.put("refundApproval",approval.summary((Map<String,Object>)r.get("refundApproval")));r.put("reviewApproval",approval.summary((Map<String,Object>)r.get("reviewApproval")));if("待退款".equals(r.get("status")))r.put("settlement",accounts.settlement(orderId,money(r.get("refund_amount"))));}
  return Map.of("returnedAmount",accounts.account(orderId).get("returned_amount"),"records",records,"options",db.options(orderId),"pending",db.pending(orderId)>0,"priceLocked",db.priceLocks(orderId)>0,
    "rights",Map.of("apply",canApply(),"review",canReview(),"inspect",inventory.canShip(),"refund",canRefund()),"employeeId",access.employeeId(),"admin",access.admin());
 }
 private List<Map<String,Object>> calculate(Long orderId,List<Line> lines){
  check(lines!=null && !lines.isEmpty(),"请选择退货商品和数量");check(db.pending(orderId)==0,"该订单已有进行中的退货，请处理完成后再申请");
  var options=db.options(orderId);var seen=new HashSet<Long>();var result=new ArrayList<Map<String,Object>>();
  for(var line:lines){check(line!=null && line.productId()!=null && line.quantity()!=null && line.quantity()>0 && seen.add(line.productId()),"商品不能重复，退货数量须为正整数");
   var p=options.stream().filter(x->id(x.get("product_id"))==line.productId()).findFirst().orElseThrow(()->new BusinessException("退货商品不属于该订单"));
   int claimed=n(p.get("claimed_quantity")),ordered=n(p.get("ordered_quantity"));check(line.quantity()<=n(p.get("shipped_quantity"))-claimed,"退货数量超过已发货的可退数量");
   // 累计比例分摊后减去此前已退金额，最后一批自动吸收分币尾差。
   BigDecimal amount=money(p.get("deal_amount")).multiply(BigDecimal.valueOf((long)claimed+line.quantity())).divide(BigDecimal.valueOf(ordered),2,RoundingMode.HALF_UP).subtract(money(p.get("claimed_amount")));
   check(amount.signum()>=0,"历史退款金额不一致，请核对订单");
   var row=new HashMap<String,Object>();row.put("productId",line.productId());row.put("productName",p.get("product_name"));row.put("unit",p.get("unit"));row.put("quantity",line.quantity());row.put("orderedQuantity",ordered);row.put("dealAmount",p.get("deal_amount"));row.put("amount",amount);result.add(row);
  }return result;
 }
 private BigDecimal total(List<Map<String,Object>> rows){return rows.stream().map(r->money(r.get("amount"))).reduce(new BigDecimal("0.00"),BigDecimal::add);}
 public Map<String,Object> preview(Long orderId,Application r){permission(canApply());readable(orderId);var o=pricing.detail(orderId);check("已确认".equals(o.get("status")),"该订单不能退货");var rows=calculate(orderId,r.items());return Map.of("items",rows,"amount",total(rows));}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void apply(Long orderId,Application r){
  permission(canApply());var order=lockOrder(orderId);reason(r.reason());check(r.requestKey()!=null && r.requestKey().matches("[a-zA-Z0-9-]{16,64}"),"请求标识无效，请重新打开申请窗口");check(db.requestExists(r.requestKey())==0,"该申请已提交，请刷新查看");
  var rows=calculate(orderId,r.items());check(r.expectedAmount()!=null && total(rows).compareTo(r.expectedAmount())==0,"退款金额已变化，请重新计算后提交");var data=new HashMap<String,Object>();data.put("returnNo","RT"+UUID.randomUUID().toString().replace("-",""));data.put("requestKey",r.requestKey());data.put("orderId",orderId);data.put("reason",r.reason().trim());data.put("amount",total(rows));data.put("employeeId",access.employeeId());try{db.insert(data);}catch(org.springframework.dao.DuplicateKeyException e){throw new BusinessException("该退货申请已提交，请刷新查看");}Long rid=id(data.get("id"));for(var row:rows){row.put("returnId",rid);db.item(row);}db.event(rid,"提交申请",r.reason().trim(),access.employeeId());approval.business("RETURN",order,rid,access.employeeId(),total(rows),r.reason());
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void reviewClient(Long orderId,Long rid,Review r){permission(canReview());stage(orderId,rid,"待审核");approval.requireClientStep("RETURN",rid,r.expectedStep());review(orderId,rid,r);}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void review(Long orderId,Long rid,Review r){permission(canReview());var row=stage(orderId,rid,"待审核");check(access.admin() || id(row.get("applicant_id"))!=access.employeeId(),"不能审核自己提交的退货申请");reason(r.reason());boolean finished=approval.returnDecision(orderId,rid,r.approved(),r.reason(),r.expectedStep());if(!r.approved()||finished)db.status(rid,r.approved()?"待收货":"已驳回");db.event(rid,r.approved()?(finished?"审核通过":"分级审核通过，等待下一级"):"审核驳回",r.reason().trim(),access.employeeId());}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void inspect(Long orderId,Long rid,Inspection r){
  permission(inventory.canShip());var originalReturn=stage(orderId,rid,"待收货");reason(r.reason());var items=db.items(rid);check(r.items()!=null && r.items().size()==items.size(),"请逐项填写本次退回商品的合格数量");var quantities=new TreeMap<Long,Integer>();for(var line:r.items()){check(line!=null && line.productId()!=null && line.goodQuantity()!=null && line.goodQuantity()>=0 && quantities.put(line.productId(),line.goodQuantity())==null,"验收商品不能重复，合格数量须为非负整数");}
  for(var item:items){Long pid=id(item.get("product_id"));check(quantities.containsKey(pid) && quantities.get(pid)<=n(item.get("quantity")),"合格数量不能超过申请退货数量");}
  for(var e:quantities.entrySet()){
   var p=stock.lockProduct(e.getKey());check(p!=null,"产品已删除，请先恢复产品资料");check(p.get("stock")!=null,"实物库存未登记，请先盘点后验收");long after=id(p.get("stock"))+e.getValue();check(after<=Integer.MAX_VALUE,"入库后超过库存上限");
   db.inspect(rid,e.getKey(),e.getValue());var log=new HashMap<String,Object>();log.put("productId",e.getKey());log.put("productName",p.get("name"));log.put("action","退货验收");log.put("before",p.get("stock"));log.put("after",after);log.put("reservedBefore",p.get("reserved_stock"));log.put("reservedAfter",p.get("reserved_stock"));log.put("orderId",orderId);log.put("reason","退货单#"+rid+"；合格入库"+e.getValue()+"件，验收说明见退货记录");log.put("operatorId",access.employeeId());stock.log(log);if(e.getValue()>0)stock.stock(e.getKey(),(int)after,n(p.get("reserved_stock")));
  }
  db.status(rid,"待退款");db.event(rid,"收货验收",r.reason().trim(),access.employeeId());approval.business("REFUND",db.lockOrder(orderId),rid,id(originalReturn.get("applicant_id")),money(originalReturn.get("refund_amount")),"退货验收完成，申请退款或冲减欠款授权；"+r.reason());
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void refund(Long orderId,Long rid,Refund r){
  permission(canRefund());var row=stage(orderId,rid,"待退款");reason(r.reason());
  BigDecimal total=money(row.get("refund_amount"));var plan=accounts.settlement(orderId,total);BigDecimal cash=r.cashAmount()==null?(BigDecimal)plan.get("defaultCash"):r.cashAmount();
  check(cash.signum()>=0 && cash.scale()<=2 && cash.compareTo((BigDecimal)plan.get("minCash"))>=0 && cash.compareTo((BigDecimal)plan.get("maxCash"))<=0,"现金退款超出已收款或可冲欠款范围，请刷新结算金额");BigDecimal credit=total.subtract(cash);
  check(r.method()!=null && List.of("银行转账","原路退回","现金","无需付款").contains(r.method()),"退款方式不正确");check(cash.signum()==0?"无需付款".equals(r.method()):!"无需付款".equals(r.method()),"无现金退款请选择无需付款，有现金退款须登记实际支付方式");
  check(r.referenceNo()!=null && !r.referenceNo().isBlank() && r.referenceNo().length()<=100,"请填写100字以内的退款流水号或结算凭证编号");String ref=r.referenceNo().trim();check(db.refundReference(ref)==0,"该凭证已登记，请核对");
  approval.requireRefund(db.lockOrder(orderId),row,r.reason());
  try{db.refundRecord(rid,orderId,cash,credit,r.method(),ref,r.reason().trim(),access.employeeId());}catch(org.springframework.dao.DuplicateKeyException e){throw new BusinessException("该退款凭证或退货结算已登记，请刷新核对");}
  db.refundTotal(orderId,cash);db.status(rid,"已完成");db.event(rid,"退货结算",r.reason().trim(),access.employeeId());
 }
}
