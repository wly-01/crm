package com.crm.pricing;

import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import com.crm.order.OrderMapper;
import com.crm.order.Product;
import com.crm.pricing.PricingModels.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

@Service @RequiredArgsConstructor
public class PricingService {
 private final PricingMapper db;
 private final com.crm.quotation.QuotationMapper quotations;
 private final CustomerPriceMapper customerPrices;
 private final com.crm.credit.CreditService credit;
 private final com.crm.approval.ApprovalWorkflow approval;
 private final com.crm.approval.WorkflowMapper approvalDb;
 private final com.crm.auth.DataScope scope;
 private final com.crm.account.AccountService accounts;
 private final com.crm.returns.ReturnMapper returns;
 private final com.crm.inventory.InventoryService inventory;
 private final OrderMapper products;
 private final BusinessAccess access;
 private final ObjectMapper json;
 private final com.crm.order.ContractOrderService contractOrders;
 private static final BigDecimal ZERO=new BigDecimal("0.00");
 public boolean isAdmin(){return access.admin();}
 public boolean manage() { return access.admin() || access.roleCodes().stream().anyMatch(r->List.of("ROLE_OPERATOR","ROLE_SALES_MANAGER","ROLE_SALES_DIRECTOR","ROLE_ORDER_SPECIALIST").contains(r)); }
 public boolean canOrder() { return manage() || access.sales(); }
 private void requireManage() { if(!manage()) fail("仅管理员、运营、销售经理、销售总监或订单专员可以管理优惠及改价"); }
 private void requireOrder() { if(!canOrder()) fail("没有订单操作权限"); }
 private void fail(String message) { throw new BusinessException(message); }
 public String encode(Object value) { try { return json.writeValueAsString(value); } catch(Exception e) { throw new IllegalStateException(e); } }
 private <T> T decode(Object value,Class<T> type) { try { return json.readValue(value.toString(),type); } catch(Exception e) { throw new IllegalStateException(e); } }
 private long number(Object value) { return ((Number)value).longValue(); }
 private BigDecimal money(BigDecimal value) { return value.setScale(2,RoundingMode.HALF_UP); }
 private void positive(BigDecimal value,String label) { if(value==null || value.signum()<0 || value.scale()>2 || value.compareTo(new BigDecimal("999999999999.99"))>0) fail(label+"须为非负金额，最多两位小数"); }
 public List<Promotion> promotions() { return db.promotions().stream().map(r->decode(r.get("body"),Promotion.class)).toList(); }
 public List<Bundle> bundles() { return db.bundles().stream().map(r->{var b=new Bundle();b.setId(number(r.get("id")));b.setName(r.get("name").toString());b.setPrice((BigDecimal)r.get("price"));b.setEnabled(Boolean.TRUE.equals(r.get("enabled")) || "1".equals(r.get("enabled").toString()));b.setItems(Arrays.asList(decode(r.get("items"),Line[].class)));return b;}).toList(); }
 public void savePromotion(Long id,Promotion p) {
  requireManage();
  if(p.getName()==null || p.getName().isBlank() || !List.of("DISCOUNT","FULL_REDUCTION","SPECIAL_PRICE").contains(p.getType())) fail("请填写优惠名称和类型");
  if(!List.of("ALL","VIP","CUSTOMERS").contains(p.getAudience())) fail("客户范围不正确");
  if(p.getAudience().equals("CUSTOMERS") && p.getCustomerIds().isEmpty()) fail("请选择适用客户");
  for(Long c:p.getCustomerIds()) {if(db.customer(c)==null) fail("适用客户不存在");scope.requireCustomer(c,false);}
  for(Long product:p.getProductIds()) product(product);
  for(String category:p.getCategories()) if(products.findAllCategories().stream().noneMatch(c->c.getName().equals(category))) fail("适用分类不存在");
  if(p.getStartsAt()!=null && p.getEndsAt()!=null && p.getStartsAt().isAfter(p.getEndsAt())) fail("开始时间不能晚于结束时间");
  switch(p.getType()) {
   case "DISCOUNT" -> { if(p.getRate()==null || p.getRate().signum()<=0 || p.getRate().compareTo(BigDecimal.ONE)>0) fail("折扣率须大于0且不超过1，例如八五折填0.85"); }
   case "FULL_REDUCTION" -> { positive(p.getThresholdAmount(),"满减门槛");positive(p.getReduction(),"减免金额");if(p.getReduction().signum()==0 || p.getReduction().compareTo(p.getThresholdAmount())>0) fail("减免须大于0且不超过门槛"); }
   case "SPECIAL_PRICE" -> { positive(p.getSpecialPrice(),"专享单价");if(p.getProductIds().size()!=1 || !p.getCategories().isEmpty()) fail("专享价须指定一个产品"); }
  }
  var existing=id==null ? null:promotions().stream().filter(x->x.getId().equals(id)).findFirst().orElse(null);
  p.setBenefitCode(existing==null ? null:existing.getBenefitCode());
  if(p.getBenefitCode()!=null && (!p.getAudience().equals("VIP") || !p.getProductIds().isEmpty() || !p.getCategories().isEmpty() || !p.isStackable() || !(p.getBenefitCode().equals("VIP_DAILY") ? p.getType().equals("DISCOUNT"):p.getType().equals("FULL_REDUCTION")))) fail("固定VIP权益须面向全部VIP商品，满减允许叠加，且不能修改优惠类型");
  p.setId(id);
  if(id==null) db.insertPromotion(p,encode(p.getCustomerIds()),encode(p.getProductIds()),encode(p.getCategories()));
  else if(db.updatePromotion(p,encode(p.getCustomerIds()),encode(p.getProductIds()),encode(p.getCategories()))==0) fail("优惠不存在");
 }
 public void deletePromotion(Long id) { requireManage();if(promotions().stream().anyMatch(p->p.getId().equals(id) && p.getBenefitCode()!=null)) fail("固定VIP权益请使用停用，不可删除");db.deletePromotion(id); }
 public List<Promotion> vipBenefits() {return promotions().stream().filter(p->p.getBenefitCode()!=null).toList();}
 public void saveBundle(Long id,Bundle b) {
  requireManage();if(b.getName()==null || b.getName().isBlank()) fail("套餐名称不能为空");positive(b.getPrice(),"套餐价");
  var items=lines(b.getItems());BigDecimal original=items.stream().map(Item::getOriginalAmount).reduce(ZERO,BigDecimal::add);
  if(b.getPrice().compareTo(original)>=0) fail("套餐价须低于单独购买合计");
  b.setId(id);if(id==null) db.insertBundle(b,encode(b.getItems())); else if(db.updateBundle(b,encode(b.getItems()))==0) fail("套餐不存在");
 }
 public void deleteBundle(Long id) { requireManage();db.deleteBundle(id); }
 public List<Map<String,Object>> customers() {
  return db.customers().stream().filter(c->scope.readCustomer(owner(db.customer(number(c.get("id")))))).toList();
 }
 private Long owner(Map<String,Object> c) { return c.get("ownerId")==null ? null:number(c.get("ownerId")); }
 @Transactional public void vip(Long id,boolean value) { requireManage();scope.requireCustomer(id,true);if(db.vip(id,value)==0) fail("客户不存在"); }
 private Map<String,Object> customer(Long id) {
  if(id==null) { fail("请选择客户"); }
  var c=db.customer(id);if(c==null) fail("客户不存在");
  if(!scope.writeOrder(owner(c))) fail("只能为自己负责的客户下单");return c;
 }
 private Product product(Long id) {
  var p=id==null ? null:products.findProductById(id);
  if(p==null || !"在售".equals(p.getStatus())) fail("产品不存在或已下架");return p;
 }
 private List<Item> lines(List<Line> lines) {
  if(lines==null || lines.isEmpty()) { fail("请添加商品"); }
  var result=new ArrayList<Item>();var seen=new HashSet<Long>();
  for(var line:lines) {
   if(line.quantity()==null || line.quantity()<1 || line.quantity()>1000000 || !seen.add(line.productId())) fail("商品数量须在1至1000000之间，商品不能重复");
   var p=product(line.productId());var i=new Item();i.setProductId(p.getId());i.setProductName(p.getName());i.setUnit(p.getUnit());i.setQuantity(line.quantity());i.setOriginalPrice(p.getPrice());i.setOriginalAmount(money(p.getPrice().multiply(BigDecimal.valueOf(line.quantity()))));i.setPayableAmount(i.getOriginalAmount());result.add(i);
  }
  return result;
 }
 public Quote quote(OrderRequest r) {
  if(r.quotationId()!=null)return quotationPrice(r);
  requireOrder();var c=customer(r.customerId());var q=new Quote();
  if(r.items()!=null && !r.items().isEmpty()) q.getItems().addAll(lines(r.items()));
  var availableBundles=bundles();var seenBundles=new HashSet<Long>();
  if(r.bundles()!=null) for(var line:r.bundles()) {
   if(line.quantity()==null || line.quantity()<1 || line.quantity()>1000 || !seenBundles.add(line.bundleId())) fail("套餐数量须在1至1000之间，套餐不能重复");
   var b=availableBundles.stream().filter(x->x.getId().equals(line.bundleId()) && x.isEnabled()).findFirst().orElseThrow(()->new BusinessException("套餐不存在或已停用"));
   var items=lines(b.getItems().stream().map(x->new Line(x.productId(),Math.multiplyExact(x.quantity(),line.quantity()))).toList());
   var total=items.stream().map(Item::getOriginalAmount).reduce(ZERO,BigDecimal::add);var target=money(b.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
   if(target.compareTo(total)>=0) fail("套餐当前已无优惠，请管理员调整套餐价");
   allocate(items,target);items.forEach(i->i.setBundleName(b.getName()));q.getItems().addAll(items);
   q.getDiscounts().add(Map.of("name",b.getName(),"type","BUNDLE","rule",b,"amount",total.subtract(target)));
  }
  if(q.getItems().isEmpty()) fail("请添加商品或套餐");
  var all=promotions();var selected=new ArrayList<Promotion>();
  if(r.promotionIds()!=null) for(Long id:new LinkedHashSet<>(r.promotionIds())) {
   var p=all.stream().filter(x->x.getId().equals(id)).findFirst().orElseThrow(()->new BusinessException("优惠不存在"));
   if(p.getBenefitCode()!=null) continue;
   if(!eligible(p,c)) fail("优惠不适用于该客户或不在有效期内："+p.getName());selected.add(p);
  }
  var priceRules=selected.stream().filter(p->!p.getType().equals("FULL_REDUCTION")).toList();
  for(var p:priceRules) if(q.getItems().stream().noneMatch(i->matches(p,i))) fail("所选商品不在优惠适用范围："+p.getName());
  for(var i:q.getItems()) for(var p:priceRules) if(matches(p,i)) {
   if(i.getBundleName()!=null) fail("套餐商品不能再使用折扣或专享价");
   if(priceRules.stream().filter(x->matches(x,i)).count()>1) fail("同一商品只能选择一种折扣或专享价");
   var before=i.getPayableAmount();BigDecimal target=p.getType().equals("DISCOUNT") ? money(before.multiply(p.getRate())):money(p.getSpecialPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
   if(target.compareTo(before)>0) fail("专享价不能高于产品原价");i.setPayableAmount(target);
   q.getDiscounts().add(Map.of("name",p.getName(),"type",p.getType(),"rule",p,"productId",i.getProductId(),"amount",before.subtract(target)));
  }
  boolean vip=number(c.get("vip"))==1;
  if(vip) applyVipPrices(q,c,all);
  var full=selected.stream().filter(p->p.getType().equals("FULL_REDUCTION")).toList();
  if(full.size()>1) fail("同一订单只能选择一个满减策略");
  Promotion fullRule=null;BigDecimal fullSaving=ZERO;
  for(var p:full) {
   if(!p.isStackable() && !q.getDiscounts().isEmpty()) fail("该满减不能与其他优惠叠加");
   var subtotal=sum(q.getItems().stream().filter(i->matches(p,i)).toList());
   if(subtotal.compareTo(p.getThresholdAmount())<0) fail("未达到满减门槛："+p.getName());
   fullRule=p;fullSaving=p.getReduction();
  }
  if(vip) for(var p:all) if(p.getBenefitCode()!=null && p.getType().equals("FULL_REDUCTION") && eligible(p,c) && sum(q.getItems()).compareTo(p.getThresholdAmount())>=0 && p.getReduction().compareTo(fullSaving)>0) { fullRule=p;fullSaving=p.getReduction(); }
  if(fullRule!=null) {
   var rule=fullRule;var scope=q.getItems().stream().filter(i->matches(rule,i)).toList();
   allocate(scope,sum(scope).subtract(rule.getReduction()));
   q.getDiscounts().add(Map.of("name",rule.getName(),"type",rule.getType(),"rule",rule,"amount",rule.getReduction()));
  }
  finish(q);
  if(r.manualAmount()!=null) { requireManage();manual(q,r.manualAmount(),r.reason()); }
  return q;
 }
 // VIP普通商品自动比较九五折与适用专享价；套餐价不重复折扣。
 private void applyVipPrices(Quote q,Map<String,Object> customer,List<Promotion> all) {
  var candidates=all.stream().filter(p->eligible(p,customer) && ("VIP_DAILY".equals(p.getBenefitCode()) || p.getType().equals("SPECIAL_PRICE"))).toList();
  for(var item:q.getItems()) {
   if(item.getBundleName()!=null) continue;
   BigDecimal best=item.getPayableAmount();Promotion winner=null;
   for(var p:candidates) if(matches(p,item)) {
    var price=p.getType().equals("DISCOUNT") ? money(item.getOriginalAmount().multiply(p.getRate())):money(p.getSpecialPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
    if(price.compareTo(best)<0) {best=price;winner=p;}
   }
   if(winner!=null) {
    var saving=item.getPayableAmount().subtract(best);item.setPayableAmount(best);
    q.getDiscounts().add(Map.of("name",winner.getName(),"type",winner.getType(),"rule",winner,"productId",item.getProductId(),"amount",saving));
   }
  }
 }
 // 可用性由后端判断，前端只展示原因，满减会考虑当前已选的商品优惠。
 public Map<String,Object> options(OrderRequest request) {
  requireOrder();var c=customer(request.customerId());var options=new ArrayList<Map<String,Object>>();
  boolean hasItems=request.items()!=null && !request.items().isEmpty() || request.bundles()!=null && !request.bundles().isEmpty();
  for(var p:promotions()) {
   if(p.getBenefitCode()!=null) continue;
   boolean applicable=eligible(p,c);String reason=applicable ? "选择商品后计算优惠" : "客户不符合条件、策略已停用或不在有效期";
   if(applicable && hasItems) {
    var ids=new LinkedHashSet<Long>();if(request.promotionIds()!=null) ids.addAll(request.promotionIds());ids.add(p.getId());
    try { quote(new OrderRequest(request.customerId(),request.items(),request.bundles(),new ArrayList<>(ids),null,null));reason="可使用"; }
    catch(BusinessException e) { applicable=false;reason=e.getMessage(); }
   }
   options.add(Map.of("promotion",p,"applicable",applicable,"reason",reason));
  }
  return Map.of("customer",c,"promotions",options);
 }
 private boolean eligible(Promotion p,Map<String,Object> c) {
  var now=LocalDateTime.now();return p.isEnabled() && (p.getStartsAt()==null || !now.isBefore(p.getStartsAt())) && (p.getEndsAt()==null || !now.isAfter(p.getEndsAt())) && (p.getAudience().equals("ALL") || p.getAudience().equals("VIP") && number(c.get("vip"))==1 || p.getAudience().equals("CUSTOMERS") && p.getCustomerIds().contains(number(c.get("id"))));
 }
 private boolean matches(Promotion p,Item i) {
  return p.getProductIds().isEmpty() && p.getCategories().isEmpty() || p.getProductIds().contains(i.getProductId()) || p.getCategories().contains(product(i.getProductId()).getCategory());
 }
 private BigDecimal sum(List<Item> items) { return items.stream().map(Item::getPayableAmount).reduce(ZERO,BigDecimal::add); }
 // 按当前金额分摊，最后一行吸收分币尾差，确保明细合计始终等于订单金额。
 private void allocate(List<Item> items,BigDecimal target) {
  var total=sum(items);if(target.signum()<0 || target.compareTo(total)>0) fail("优惠后金额不能为负或超过原金额");
  BigDecimal remaining=target,base=total;
  for(int n=0;n<items.size();n++) {
   var i=items.get(n);var old=i.getPayableAmount();
   var share=n==items.size()-1 ? remaining : base.signum()==0 ? ZERO:remaining.multiply(old).divide(base,2,RoundingMode.HALF_UP).min(old).min(remaining);
   i.setPayableAmount(share);remaining=remaining.subtract(share);base=base.subtract(old);
  }
 }
 private void finish(Quote q) {
  q.setOriginalAmount(q.getItems().stream().map(Item::getOriginalAmount).reduce(ZERO,BigDecimal::add));q.setPayableAmount(sum(q.getItems()));q.setDiscountAmount(q.getOriginalAmount().subtract(q.getPayableAmount()));
  q.getItems().forEach(i->{i.setDiscountAmount(i.getOriginalAmount().subtract(i.getPayableAmount()));i.setDealPrice(i.getPayableAmount().divide(BigDecimal.valueOf(i.getQuantity()),4,RoundingMode.HALF_UP));});
 }
 private void manual(Quote q,BigDecimal amount,String reason) {
  positive(amount,"调整后金额");if(reason==null || reason.isBlank() || reason.length()>500) fail("请填写500字以内的改价原因");
  var before=q.getPayableAmount();if(amount.compareTo(q.getOriginalAmount())>0) fail("调整金额不能超过商品原价合计");if(amount.compareTo(before)>0) q.getItems().forEach(i->i.setPayableAmount(i.getOriginalAmount()));allocate(q.getItems(),money(amount));finish(q);q.getDiscounts().add(Map.of("name","人工调整","type","MANUAL","reason",reason,"amount",before.subtract(amount)));
 }
 public List<Map<String,Object>> orders() { return db.orders().stream().filter(o->canRead(o)).map(this::approvalInfo).toList(); }
 private Map<String,Object> approvalInfo(Map<String,Object> o){if(o.get("request_json")!=null){var request=decode(o.get("request_json"),OrderRequest.class);if(request.quotationId()!=null){o.put("quotation_id",request.quotationId());var source=quotations.get(request.quotationId());if(source!=null)o.put("quotation_no",source.get("quotation_no"));}}contractOrders.mask(o);o.put("credit_risk",credit.orderRisk(o));o.put("price_approval_required", "草稿".equals(o.get("status"))&&approval.required(o));o.put("approvals",approvalDb.forOrder(number(o.get("id"))).stream().filter(approval::readable).map(a->Map.of("id",a.get("id"),"type",a.get("type"),"status",a.get("status"))).toList());return o;}
 private boolean canRead(Map<String,Object> o) { return scope.readOrder(scope.number(o.get("owner_id"))); }
 public Map<String,Object> detail(Long id) {
  var o=db.order(id);if(o==null || !canRead(o)) fail("订单不存在或没有查看权限");
  approvalInfo(o);o.put("return_price_locked",returns.priceLocks(id)>0);o.putAll(inventory.fulfillment(id));o.put("items",db.items(id));o.put("logs",db.logs(id));o.put("contract_events",contractOrders.history(id));o.put("request",decode(o.remove("request_json"),OrderRequest.class));o.put("discounts",decode(o.get("discounts"),Object.class));
  return o;
 }
 @Transactional public Map<String,Object> save(Long id,OrderRequest r) {
  if(id==null&&r.quotationId()!=null)fail("请通过报价单转为订单，不能直接指定报价来源");
  return saveInternal(id,r);
 }
 @Transactional public Long createFromQuotation(Long qid){
  var source=quotations.lock(qid);if(source==null||!"客户已接受".equals(source.get("status"))||java.time.LocalDate.parse(source.get("valid_until").toString()).isBefore(java.time.LocalDate.now()))fail("报价未接受或已失效");
  if(!scope.writeOrder(number(source.get("owner_id"))))fail("没有报价转单权限");
  var request=approvalEncodeObject(source.get("request_json"));var lines=new ArrayList<Line>();for(var line:json.convertValue(request.get("items"),java.util.List.class)){var item=(Map<?,?>)line;lines.add(new Line(((Number)item.get("productId")).longValue(),((Number)item.get("quantity")).intValue()));}
  var r=new OrderRequest(number(source.get("customer_id")),lines,List.of(),List.of(),null,"报价单转单",null,java.time.LocalDate.now(),qid);
  return number(saveInternal(null,r).get("id"));
 }
 private Map<String,Object> approvalEncodeObject(Object value){return decode(value,Map.class);}
 private Quote quotationPrice(OrderRequest r){
  requireOrder();customer(r.customerId());var source=quotations.get(r.quotationId());if(source==null||!scope.readOrder(number(source.get("owner_id")))||!Objects.equals(number(source.get("customer_id")),r.customerId())||!List.of("客户已接受","已转订单").contains(source.get("status")))fail("报价来源无效或无权限");
  if(r.manualAmount()!=null||r.bundles()!=null&&!r.bundles().isEmpty()||r.promotionIds()!=null&&!r.promotionIds().isEmpty())fail("报价来源订单不能叠加优惠或直接覆盖报价，请通过正式改价流程处理");
  var snap=approvalEncodeObject(source.get("price_snapshot"));var q=json.convertValue(snap.get("quote"),Quote.class);
  var expected=q.getItems().stream().map(i->new Line(i.getProductId(),i.getQuantity())).toList();if(!Objects.equals(expected,r.items()))fail("报价来源订单不能改变商品和数量，请重新报价");
  for(var item:q.getItems()){var p=quotations.product(item.getProductId());if(p==null||!"在售".equals(p.get("status")))fail("报价商品已下架，不能确认订单");}return q;
 }
 private Map<String,Object> saveInternal(Long id,OrderRequest r) {
  requireOrder();Map<String,Object> old=null;
  if(id!=null) { old=db.lockOrder(id);if(old==null || !canRead(old)) fail("订单不存在或无权修改");if(!"草稿".equals(old.get("status"))) fail("仅草稿可以修改商品与优惠；确认订单请使用调整价格");if(!Objects.equals(number(old.get("customer_id")),r.customerId())) fail("已有订单不能更换客户，请另建订单"); }
  if(old!=null&&!Objects.equals(decode(old.get("request_json"),OrderRequest.class).quotationId(),r.quotationId()))fail("不能更换订单的报价来源");
  if(id!=null)approval.invalidate(id,"草稿商品、优惠或价格重新保存，原价格审批失效");
  if(r.orderDate()==null){
   java.time.LocalDate date=old==null?java.time.LocalDate.now():decode(old.get("request_json"),OrderRequest.class).orderDate();
   if(date==null)date=java.time.LocalDate.parse(old.get("created_at").toString().substring(0,10));
   r=new OrderRequest(r.customerId(),r.items(),r.bundles(),r.promotionIds(),r.manualAmount(),r.reason(),r.contractId(),date,r.quotationId());
  }
  var q=quote(r);var c=customer(r.customerId());var data=new HashMap<String,Object>();
  data.put("id",id);data.put("orderNo","SO"+System.currentTimeMillis()+UUID.randomUUID().toString().substring(0,6));data.put("customerId",r.customerId());data.put("customerName",c.get("name"));data.put("ownerId",r.quotationId()==null?access.employeeId():quotations.get(r.quotationId()).get("owner_id"));data.put("originalAmount",q.getOriginalAmount());data.put("discountAmount",q.getDiscountAmount());data.put("payableAmount",q.getPayableAmount());data.put("requestJson",encode(r));data.put("discounts",encode(q.getDiscounts()));
  if(id==null) {db.insertOrder(data);id=number(data.get("id"));} else {db.updateOrder(data);db.deleteItems(id);}
  contractOrders.bind(id,r.contractId(),old==null?"创建订单关联合同":"编辑草稿关联合同");
  for(var item:q.getItems()) db.insertItem(id,item);
  db.log(id,old==null ? null:(BigDecimal)old.get("payable_amount"),q.getPayableAmount(),r.reason()==null || r.reason().isBlank() ? "保存订单计价":r.reason(),access.employeeId(),encode(q));customerPrices.capture(id);return detail(id);
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> confirm(Long id) {
  requireOrder();var o=db.lockOrder(id);if(o==null || !canRead(o) || !"草稿".equals(o.get("status"))) fail("仅可确认有权限的草稿订单");
  contractOrders.confirm(id);
  var r=decode(o.get("request_json"),OrderRequest.class);var q=quote(r);var snapshot=decode(db.logs(id).get(0).get("snapshot"),Quote.class);
  if(!decode(encode(q),com.fasterxml.jackson.databind.JsonNode.class).equals(decode(encode(snapshot),com.fasterxml.jackson.databind.JsonNode.class))) fail("商品价格、套餐或优惠已变化，请重新保存订单后确认");
  credit.confirm(o);
  if(r.quotationId()==null)approval.requirePrice(o);
  var counts=new TreeMap<Long,Integer>();q.getItems().forEach(i->counts.merge(i.getProductId(),i.getQuantity(),Integer::sum));
  inventory.reserve(id,counts);
  db.status(id,"已确认");db.log(id,q.getPayableAmount(),q.getPayableAmount(),"确认订单，占用库存并锁定价格",access.employeeId(),encode(q));customerPrices.capture(id);return detail(id);
 }
 public Quote previewAdjustment(Long id,BigDecimal amount,String reason) {
  requireManage();var order=db.order(id);
  if(order==null || !canRead(order) || !List.of("草稿","已确认").contains(order.get("status"))) fail("该订单不能改价");
  if(returns.priceLocks(id)>0) fail("订单已有退货申请或退款记录，不能继续改价；驳回全部申请后可重新调整");
  credit.checkIncrease(order,amount);
  accounts.checkPrice(id,amount);
  return adjustmentQuote(order,amount,reason);
 }
 public Quote previewForApproval(Long id,BigDecimal amount,String reason) {
  requireOrder();var o=db.order(id);if(o==null || !scope.writeOrder(scope.number(o.get("owner_id"))) || !"已确认".equals(o.get("status")))fail("仅可为有权限的已确认订单申请改价");
  if(returns.priceLocks(id)>0)fail("订单有退货或退款记录，不能申请改价");positive(amount,"调整后金额");credit.checkIncrease(o,amount);accounts.checkPrice(id,amount);return adjustmentQuote(o,amount,reason);
 }
 public void validateApprovalPrice(Long id,BigDecimal amount,String reason){var o=db.order(id);if(o==null||!canRead(o)||!"已确认".equals(o.get("status"))||returns.priceLocks(id)>0)fail("订单状态或退货记录已变化，不能改价");positive(amount,"调整后金额");credit.checkIncrease(o,amount);accounts.checkPrice(id,amount);adjustmentQuote(o,amount,reason);}
 @Transactional public Map<String,Object> applyApprovedAdjustment(Long id,BigDecimal amount,String reason,Long aid){
  var o=db.lockOrder(id);var a=approval.lock(aid);
  if(o==null||!"已确认".equals(o.get("status"))||!"PRICE_CHANGE".equals(a.get("business_type"))||!Objects.equals(scope.number(a.get("order_id")),id)||!"已通过".equals(a.get("status"))||amount.compareTo((BigDecimal)a.get("requested_amount"))!=0||!approval.fingerprint(o).equals(a.get("fingerprint"))||!Objects.equals(scope.number(a.get("reviewer_id")),access.employeeId()))fail("改价审批授权无效或订单已变化");
  approval.executed(aid,"按审批金额更新价格和应收，不改变商品数量和库存");return adjustInternal(id,amount,reason.length()>500?reason.substring(0,500):reason);
 }
 private Quote adjustmentQuote(Map<String,Object> order,BigDecimal amount,String reason) {
  var r=decode(order.get("request_json"),OrderRequest.class);
  if("草稿".equals(order.get("status"))) return quote(new OrderRequest(r.customerId(),r.items(),r.bundles(),r.promotionIds(),amount,reason,r.contractId(),r.orderDate(),r.quotationId()));
  var q=decode(db.logs(number(order.get("id"))).get(0).get("snapshot"),Quote.class);
  manual(q,amount,reason);return q;
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public Map<String,Object> adjust(Long id,BigDecimal amount,String reason) {
  requireManage();var current=db.lockOrder(id);if(current==null||!canRead(current))fail("订单不存在或无权修改");if(!access.admin()&&!"草稿".equals(current.get("status")))fail("请在订单中提交改价审批，审批通过后才会生效");if("已确认".equals(current.get("status")))approval.override("PRICE_CHANGE",current,id,access.employeeId(),amount,reason);return adjustInternal(id,amount,reason);
 }
 private Map<String,Object> adjustInternal(Long id,BigDecimal amount,String reason){
  var o=db.lockOrder(id);if(o==null || !canRead(o) || !List.of("草稿","已确认").contains(o.get("status"))) fail("该订单不能改价");
  if(returns.priceLocks(id)>0) fail("订单已有退货申请或退款记录，不能继续改价");
  var r=decode(o.get("request_json"),OrderRequest.class);
  if("草稿".equals(o.get("status"))) return save(id,new OrderRequest(r.customerId(),r.items(),r.bundles(),r.promotionIds(),amount,reason,r.contractId(),r.orderDate(),r.quotationId()));
  credit.checkIncrease(o,amount);
  accounts.checkPrice(id,amount);
  approval.invalidate(id,"其他已生效价格变更替代原申请");
  var before=(BigDecimal)o.get("payable_amount");
  // 原优惠及每次改价都保留在快照内，调整金额只追加本次差额。
  var q=adjustmentQuote(o,amount,reason);
  var data=new HashMap<String,Object>();data.put("id",id);data.put("originalAmount",q.getOriginalAmount());data.put("discountAmount",q.getDiscountAmount());data.put("payableAmount",q.getPayableAmount());
  data.put("requestJson",encode(new OrderRequest(r.customerId(),r.items(),r.bundles(),List.of(),amount,reason,r.contractId(),r.orderDate(),r.quotationId())));data.put("discounts",encode(q.getDiscounts()));db.updateOrder(data);db.deleteItems(id);for(var item:q.getItems()) db.insertItem(id,item);
  db.log(id,before,amount,reason,access.employeeId(),encode(q));customerPrices.capture(id);return detail(id);
 }
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void cancel(Long id) {
  requireOrder();var o=db.lockOrder(id);if(o==null || !canRead(o) || "已取消".equals(o.get("status"))) fail("订单不存在、无权限或已取消");
  credit.lockCustomer(o);accounts.checkCancel(id);inventory.cancel(id);approval.invalidate(id,"订单已取消");
  db.status(id,"已取消");var last=db.logs(id).get(0);db.log(id,(BigDecimal)o.get("payable_amount"),(BigDecimal)o.get("payable_amount"),"取消订单，释放尚未发货的库存占用",access.employeeId(),last.get("snapshot").toString());
 }
}
