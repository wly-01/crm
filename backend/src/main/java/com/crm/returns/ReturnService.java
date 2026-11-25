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
 public record InspectionLine(Long productId,Integer receivedQuantity,Integer goodQuantity) {}
 public record Inspection(String reason,List<InspectionLine> items,Integer expectedRevision) {}
 public record Refund(String method,String referenceNo,String reason,BigDecimal cashAmount) { public Refund(String method,String referenceNo,String reason){this(method,referenceNo,reason,null);} }
 private static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 private static long id(Object v){return ((Number)v).longValue();}
 private static int n(Object v){return ((Number)v).intValue();}
 private static BigDecimal money(Object v){return new BigDecimal(v.toString());}
 private void reason(String value){check(value!=null && !value.isBlank() && value.length()<=500,"请填写500字以内的原因或处理说明");}
 public boolean canApply(){return pricing.canOrder() || access.afterSales();}
 public boolean canReview(){return access.admin() || access.enterpriseOwner() || access.director() || access.roleCodes().contains("ROLE_SALES_MANAGER");}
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
  permission(inventory.canShip());var originalReturn=stage(orderId,rid,"待收货");check(r.expectedRevision()!=null&&r.expectedRevision()==n(originalReturn.get("inspection_revision")),"验收数据已被其他人员更新或页面缺少版本，请关闭并刷新后重新核对，当前填写未保存");reason(r.reason());var items=db.items(rid);check(r.items()!=null && r.items().size()==items.size(),"请逐项填写本次退回商品的合格数量");var quantities=new TreeMap<Long,Integer>();var received=new TreeMap<Long,Integer>();for(var line:r.items()){check(line!=null && line.productId()!=null && line.receivedQuantity()!=null && line.goodQuantity()!=null && line.receivedQuantity()>=0 && line.goodQuantity()>=0 && line.goodQuantity()<=line.receivedQuantity() && quantities.put(line.productId(),line.goodQuantity())==null,"请填写实际收到数量和合格数量，合格数量不能超过实收，商品不能重复");received.put(line.productId(),line.receivedQuantity());}
  for(var item:items){Long pid=id(item.get("product_id"));check(quantities.containsKey(pid) && received.get(pid)<=n(item.get("quantity")),"实际收到数量不能超过申请退货数量");}
  boolean complete=items.stream().allMatch(item->received.get(id(item.get("product_id")))==n(item.get("quantity")));
  String evidence=r.reason().trim()+"；累计验收："+items.stream().map(item->{Long pid=id(item.get("product_id"));return item.get("product_name")+" 应退"+item.get("quantity")+"，实收"+received.get(pid)+"，合格"+quantities.get(pid)+"，不合格"+(received.get(pid)-quantities.get(pid));}).collect(java.util.stream.Collectors.joining("；"));
  for(var item:items){Long pid=id(item.get("product_id"));db.inspect(rid,pid,received.get(pid),quantities.get(pid));}
  db.inspectionVersion(rid);
  if(!complete){db.event(rid,"收货差异暂存",evidence,access.employeeId());return;}
  restock(orderId,rid,quantities);
  db.status(rid,"待退款");db.event(rid,"收货验收",evidence,access.employeeId());approval.business("REFUND",db.lockOrder(orderId),rid,id(originalReturn.get("applicant_id")),money(originalReturn.get("refund_amount")),"退货验收完成，申请退款或冲减欠款授权；"+r.reason());
 }
 private void restock(Long orderId,Long rid,SortedMap<Long,Integer> quantities){
  for(var e:quantities.entrySet()){
   if(e.getValue()==0)continue;
   var p=stock.lockProduct(e.getKey());check(p!=null,"产品已删除，请先恢复产品资料");check(p.get("stock")!=null,"实物库存未登记，请先盘点后验收");long after=id(p.get("stock"))+e.getValue();check(after<=Integer.MAX_VALUE,"入库后超过库存上限");
   var log=new HashMap<String,Object>();log.put("productId",e.getKey());log.put("productName",p.get("name"));log.put("action","退货验收");log.put("before",p.get("stock"));log.put("after",after);log.put("reservedBefore",p.get("reserved_stock"));log.put("reservedAfter",p.get("reserved_stock"));log.put("orderId",orderId);log.put("reason","退货单#"+rid+"；合格入库"+e.getValue()+"件，验收说明见退货记录");log.put("operatorId",access.employeeId());stock.log(log);if(e.getValue()>0)stock.stock(e.getKey(),(int)after,n(p.get("reserved_stock")));
  }
 }
 public record DifferenceRequest(String reason,BigDecimal expectedAmount,Integer expectedRevision){}
 private boolean canRequestDifference(){return inventory.canShip()||canApply();}
 private Map<String,Object> differenceCalculation(Long orderId,Map<String,Object> ret){
  Long rid=id(ret.get("id"));var items=db.items(rid);var options=db.options(orderId);var rows=new ArrayList<Map<String,Object>>();BigDecimal amount=BigDecimal.ZERO;boolean shortReceipt=false;long count=0;
  for(var item:items){check(item.get("received_quantity")!=null&&item.get("good_quantity")!=null,"请先逐项登记实际收到数量和合格数量，并暂存验收结果");
   int requested=n(item.get("quantity")),received=n(item.get("received_quantity")),good=n(item.get("good_quantity"));check(received>=0&&received<=requested&&good>=0&&good<=received,"验收数量不一致，请重新核对");shortReceipt|=received<requested;count+=received;
   var basis=options.stream().filter(o->id(o.get("product_id"))==id(item.get("product_id"))).findFirst().orElseThrow(()->new BusinessException("退货商品的原成交记录缺失"));
   int prior=n(basis.get("claimed_quantity"))-requested;BigDecimal priorAmount=money(basis.get("claimed_amount")).subtract(money(item.get("refund_amount")));
   BigDecimal settled=money(basis.get("deal_amount")).multiply(BigDecimal.valueOf((long)prior+received)).divide(BigDecimal.valueOf(n(basis.get("ordered_quantity"))),2,RoundingMode.HALF_UP).subtract(priorAmount);
   check(prior>=0&&settled.signum()>=0&&settled.compareTo(money(item.get("refund_amount")))<=0,"历史退货分摊不一致，请核对后再结案");
   var row=new HashMap<String,Object>();row.put("productId",item.get("product_id"));row.put("productName",item.get("product_name"));row.put("quantity",requested);row.put("received",received);row.put("good",good);row.put("bad",received-good);row.put("missing",requested-received);row.put("amount",settled);rows.add(row);amount=amount.add(settled);
  }
  check(shortReceipt,"商品已全部收齐，请使用正常验收流程");return Map.of("items",rows,"amount",amount,"originalAmount",ret.get("refund_amount"),"revision",ret.get("inspection_revision"),"receivedCount",count);
 }
 public Map<String,Object> differenceInfo(Long orderId,Long rid){
  readable(orderId);var ret=db.list(orderId).stream().filter(r->id(r.get("id"))==rid).findFirst().orElseThrow(()->new BusinessException("退货单不存在"));
  var result=new HashMap<String,Object>();result.put("status",ret.get("status"));result.put("closed",ret.get("difference_closed"));result.put("amount",ret.get("difference_amount"));result.put("reason",ret.get("difference_reason"));result.put("canRequest",false);
  if("待收货".equals(ret.get("status"))){var items=db.items(rid);boolean ready=items.stream().allMatch(i->i.get("received_quantity")!=null&&i.get("good_quantity")!=null)&&items.stream().anyMatch(i->n(i.get("received_quantity"))<n(i.get("quantity")));if(ready){result.put("preview",differenceCalculation(orderId,ret));result.put("canRequest",canRequestDifference());}}
  var a=approval.latest("RETURN_DIFFERENCE",rid);result.put("approval",approval.summary(a));result.put("canWithdraw",a!=null&&"差异待审批".equals(ret.get("status"))&&"审批中".equals(a.get("status"))&&id(a.get("applicant_id"))==access.employeeId());return result;
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void requestDifference(Long orderId,Long rid,DifferenceRequest r){
  permission(canRequestDifference());var ret=stage(orderId,rid,"待收货");reason(r.reason());var preview=differenceCalculation(orderId,ret);check(r.expectedRevision()!=null&&r.expectedRevision()==n(ret.get("inspection_revision"))&&r.expectedAmount()!=null&&r.expectedAmount().compareTo((BigDecimal)preview.get("amount"))==0,"验收数量或核定金额已变化，请重新打开差异结案申请");
  db.requestDifference(rid,r.reason().trim(),(BigDecimal)preview.get("amount"),approval.encode(preview));approval.business("RETURN_DIFFERENCE",db.lockOrder(orderId),rid,access.employeeId(),(BigDecimal)preview.get("amount"),r.reason());db.event(rid,"申请差异结案",r.reason().trim()+"；原申请金额"+ret.get("refund_amount")+"；按实收核定"+preview.get("amount")+"；待审批，不入库不退款",access.employeeId());
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void differenceDecision(Long orderId,Long rid,boolean pass,String why,Integer expectedStep){
  var ret=stage(orderId,rid,"差异待审批");reason(why);var a=approval.latest("RETURN_DIFFERENCE",rid);check(a!=null&&"审批中".equals(a.get("status")),"差异审批已处理，请刷新");check(id(a.get("applicant_id"))!=access.employeeId(),"差异结案申请人不能自审");check(expectedStep==null||expectedStep==n(a.get("current_step")),"审批节点已变化，请刷新");var preview=differenceCalculation(orderId,ret);check(money(ret.get("difference_amount")).compareTo((BigDecimal)preview.get("amount"))==0,"差异核定金额已变化，请重新申请");
  boolean finished=approval.decide(a,pass,why);if(!pass){db.status(rid,"待收货");db.event(rid,"差异结案驳回",why,access.employeeId());return;}if(!finished){db.event(rid,"差异结案分级通过",why,access.employeeId());return;}
  var counts=new TreeMap<Long,Integer>();for(var row:(List<Map<String,Object>>)preview.get("items")){counts.put(id(row.get("productId")),n(row.get("good")));db.settleDifferenceLine(rid,id(row.get("productId")),money(row.get("amount")));}restock(orderId,rid,counts);
  BigDecimal amount=(BigDecimal)preview.get("amount");boolean empty=((Number)preview.get("receivedCount")).longValue()==0;db.closeDifference(rid,amount,empty?"已完成":"待退款");approval.executed(id(a.get("id")),"差异核定已执行，仅合格品入库，未收到数量不退款并释放可退数量");db.event(rid,"差异结案通过",why+"；核定金额"+amount+"；"+(empty?"零收货直接结束，无入库及退款":"合格品已入库，等待退款授权"),access.employeeId());
  if(!empty)approval.business("REFUND",db.lockOrder(orderId),rid,id(ret.get("applicant_id")),amount,"差异结案通过，按实际退回数量核定退款或冲减欠款；"+why);
 }
 @Transactional public void withdrawDifference(Long orderId,Long rid,String why){stage(orderId,rid,"差异待审批");reason(why);approval.cancelBusiness("RETURN_DIFFERENCE",rid,why);db.status(rid,"待收货");db.event(rid,"撤回差异结案",why,access.employeeId());}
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
