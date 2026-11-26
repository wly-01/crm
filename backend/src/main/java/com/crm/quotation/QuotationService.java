package com.crm.quotation;
import com.crm.auth.*;
import com.crm.approval.ApprovalEngine;
import com.crm.common.BusinessException;
import com.crm.pricing.*;
import com.crm.pricing.PricingModels.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.*;
import java.math.*;
@Service @RequiredArgsConstructor
public class QuotationService {
 private final com.crm.common.ListPages pages;private final QuotationMapper db;private final BusinessAccess access;private final DataScope scope;private final ApprovalEngine engine;private final PricingService pricing;private final ObjectMapper json;
 private static Long id(Object v){return v==null?null:((Number)v).longValue();}
 private static int rev(Map<String,Object> q){return ((Number)q.get("revision")).intValue();}
 private static void check(boolean b,String message){if(!b)throw new BusinessException(message);}
 private void note(String s){check(s!=null&&!s.isBlank()&&s.length()<=500,"请填写500字以内的说明");}
 private boolean read(Map<String,Object> q){return q!=null&&scope.readOrder(id(q.get("owner_id")))&&scope.customerVisible(id(q.get("customer_id")));}
 private boolean write(Map<String,Object> q){return read(q)&&pricing.canOrder()&&scope.writeOrder(id(q.get("owner_id")));}
 private Map<String,Object> locked(Long id,boolean writable){var q=db.lock(id);check(read(q)&&(!writable||write(q)),"报价单不存在或无操作权限");return q;}
 private boolean expired(Map<String,Object> q){return LocalDate.parse(q.get("valid_until").toString()).isBefore(LocalDate.now());}
 private void revision(Map<String,Object> q,int expected){check(rev(q)==expected,"报价单版本已变化，请刷新后操作");}
 private void round(Map<String,Object> q,Integer expected){check(expected!=null&&expected==((Number)q.get("approval_round")).intValue(),"报价审批轮次已变化或页面缺少轮次，请刷新后重试");}
 private void event(Map<String,Object> q,String action,String why){db.event(id(q.get("id")),rev(q),action,why,access.employeeId(),engine.encode(q));}
 public record Line(Long productId,Integer quantity,BigDecimal unitPrice){}
 public record Request(Long customerId,String name,LocalDate quotationDate,LocalDate validUntil,List<Line> items,String reason,String remark,int expectedRevision){}
 /** Shared calculation/validation, without creating a formal quotation. */
 @Transactional public Map<String,Object> preview(Request r){return build(r);}
 private Map<String,Object> build(Request r){
  check(pricing.canOrder(),"没有报价操作权限");scope.requireCustomer(r.customerId(),true);
  check(r.name()!=null&&!r.name().isBlank()&&r.name().length()<=200,"请填写200字以内报价名称");var date=r.quotationDate()==null?LocalDate.now():r.quotationDate();check(!date.isAfter(LocalDate.now())&&r.validUntil()!=null&&!r.validUntil().isBefore(LocalDate.now())&&!r.validUntil().isBefore(date),"报价有效期不得早于今天或报价日期");
  check(r.items()!=null&&!r.items().isEmpty()&&r.items().size()<=100,"请选择1至100条商品");check(r.remark()==null||r.remark().length()<=1000,"备注最多1000字");
  var q=new Quote();var products=new ArrayList<Map<String,Object>>();var seen=new HashSet<Long>();BigDecimal original=BigDecimal.ZERO,total=BigDecimal.ZERO;
  for(var line:r.items()){check(line!=null&&line.productId()!=null&&line.quantity()!=null&&line.quantity()>0&&line.quantity()<=1000000&&seen.add(line.productId()),"商品不能重复，数量须为1至1000000的整数");var p=db.product(line.productId());check(p!=null&&"在售".equals(p.get("status")),"商品不存在或已下架");var price=(BigDecimal)p.get("price");var offered=line.unitPrice()==null?price:line.unitPrice();check(offered.signum()>=0&&offered.scale()<=2&&offered.compareTo(new BigDecimal("9999999999.99"))<=0,"报价单价须为非负金额，最多两位小数");var item=new Item();item.setProductId(line.productId());item.setProductName(p.get("name").toString());item.setUnit((String)p.get("unit"));item.setQuantity(line.quantity());item.setOriginalPrice(price);item.setDealPrice(offered.setScale(4));item.setOriginalAmount(price.multiply(BigDecimal.valueOf(line.quantity())).setScale(2));item.setPayableAmount(offered.multiply(BigDecimal.valueOf(line.quantity())).setScale(2));item.setDiscountAmount(item.getOriginalAmount().subtract(item.getPayableAmount()));q.getItems().add(item);original=original.add(item.getOriginalAmount());total=total.add(item.getPayableAmount());products.add(p);}
  check(total.compareTo(new BigDecimal("999999999999.99"))<=0,"报价金额超出上限");boolean special=q.getItems().stream().anyMatch(i->i.getOriginalPrice().compareTo(i.getDealPrice())!=0);if(special)note(r.reason());
  q.setOriginalAmount(original.setScale(2));q.setPayableAmount(total.setScale(2));q.setDiscountAmount(original.subtract(total).setScale(2));q.getDiscounts().add(Map.of("name","报价单协议价","amount",q.getDiscountAmount()));
  var customer=db.customer(r.customerId());var row=new HashMap<String,Object>();row.put("customer",r.customerId());row.put("customerName",customer.get("name"));row.put("owner",access.employeeId());row.put("name",r.name().trim());row.put("date",date);row.put("until",r.validUntil());row.put("request",engine.encode(r));row.put("snapshot",engine.encode(Map.of("quote",q,"products",products)));row.put("amount",total);row.put("reason",r.reason());row.put("remark",r.remark());return row;
 }
 @Transactional public Map<String,Object> save(Long qid,Request r){Map<String,Object> old=null;if(qid!=null){old=locked(qid,true);revision(old,r.expectedRevision());check(List.of("草稿","已驳回","已批准","客户已拒绝").contains(old.get("status")),"当前状态不可修改，请先撤回审批或保留已接受的报价");check(Objects.equals(id(old.get("customer_id")),r.customerId()),"已有报价不能更换客户");}
  var row=build(r);if(old==null){row.put("no","BJ"+UUID.randomUUID().toString().replace("-",""));db.insert(row);qid=id(row.get("id"));}else{event(old,"修订前归档","编辑报价，旧版本留档");row.put("id",qid);db.edit(row);}var q=db.get(qid);event(q,old==null?"创建草稿":"修订草稿","保存商品和价格快照");return detail(qid);}
 private List<Map<String,Object>> nodes(Map<String,Object> q){return q.get("steps")==null?new ArrayList<>():engine.levels(q.get("steps"));}
 private boolean canReview(Map<String,Object> q){if(!read(q)||expired(q)||!"待审批".equals(q.get("status"))||Objects.equals(id(q.get("applicant_id")),access.employeeId()))return false;var nodes=nodes(q);int index=((Number)q.get("current_step")).intValue()-1;if(index<0||index>=nodes.size())return false;var node=nodes.get(index);if(!Objects.equals(id(node.get("approverId")),access.employeeId()))return false;var used=new HashSet<Long>();nodes.forEach(n->{if(n.get("reviewerId")!=null)used.add(id(n.get("reviewerId")));});return engine.candidates(node.get("role").toString(),Map.of("owner_id",q.get("owner_id")),id(q.get("applicant_id")),used).stream().anyMatch(p->Objects.equals(id(p.get("id")),access.employeeId()));}
 private boolean canTransfer(Map<String,Object> q){return read(q)&&!expired(q)&&"待审批".equals(q.get("status"))&&(access.admin()||canReview(q));}
 private List<Map<String,Object>> transferCandidates(Map<String,Object> q){
  var steps=nodes(q);int index=((Number)q.get("current_step")).intValue()-1;
  check(index>=0&&index<steps.size()&&"待处理".equals(steps.get(index).get("status")),"当前节点已变化，请刷新");
  var excluded=new HashSet<Long>();for(var node:steps){excluded.add(id(node.get("approverId")));if(node.get("reviewerId")!=null)excluded.add(id(node.get("reviewerId")));}
  return engine.candidates(steps.get(index).get("role").toString(),Map.of("owner_id",q.get("owner_id")),id(q.get("applicant_id")),excluded).stream().map(e->Map.<String,Object>of("id",e.get("id"),"name",e.get("name"))).toList();
 }
 public List<Map<String,Object>> transferOptions(Long qid){var q=db.get(qid);check(canTransfer(q),"没有当前报价节点转交权限");return transferCandidates(q);}
 public record Transfer(int expectedRevision,int expectedStep,Long expectedApproverId,Long employeeId,String note,Integer expectedRound){}
 @Transactional public Map<String,Object> transfer(Long qid,Transfer r){
  var q=locked(qid,false);revision(q,r.expectedRevision());round(q,r.expectedRound());check(canTransfer(q),"没有当前报价节点转交权限");note(r.note());
  int step=((Number)q.get("current_step")).intValue();check(step==r.expectedStep(),"审批已流转，请刷新");var steps=nodes(q);var node=steps.get(step-1);
  check(r.expectedApproverId()!=null&&Objects.equals(id(node.get("approverId")),r.expectedApproverId()),"审批人已变化，请刷新后转交");
  var target=transferCandidates(q).stream().filter(e->Objects.equals(id(e.get("id")),r.employeeId())).findFirst().orElseThrow(()->new BusinessException("接收人须符合当前节点角色、部门范围且正常在职，不能为申请人或其他节点审批人"));
  String from=node.get("approverName")+"（#"+node.get("approverId")+"）";
  node.put("approverId",target.get("id"));node.put("approverName",target.get("name"));
  db.flow(qid,"待审批",engine.encode(steps),q.get("rule_snapshot").toString(),id(q.get("applicant_id")),step);
  event(db.get(qid),"转交审批","第"+step+"级："+from+" → "+target.get("name")+"（#"+target.get("id")+"）；"+r.note().trim());return detail(qid);
 }
 private Map<String,Object> decorate(Map<String,Object> row){var q=new HashMap<>(row);q.put("snapshot",engine.object(row.get("price_snapshot")));q.put("request",engine.object(row.get("request_json")));q.put("steps",nodes(row));q.put("canWrite",write(row));q.put("canReview",canReview(row));q.put("canTransfer",canTransfer(row));q.put("expired",expired(row)&&!"已转订单".equals(row.get("status")));return q;}
 public List<Map<String,Object>> list(){return db.list().stream().filter(this::read).map(this::decorate).toList();}
 public Map<String,Object> page(int page,int size,String keyword,String status,String tab){
  check(List.of("","todo","mine","done","all").contains(tab),"报价列表范围无效");
  if(tab.equals("all"))check(access.admin()||access.director()||access.enterpriseOwner()||scope.manager(),"没有报价管理范围权限");
  var q=pages.query("quotes",page,size,keyword,status);q.put("tab",tab);q.put("admin",access.admin());
  boolean menus=access.allowed("/api/sales-orders","GET")&&access.allowed("/api/approvals","GET");
  q.put("manager",menus&&scope.manager());q.put("director",menus&&access.director());q.put("enterpriseOwner",menus&&access.enterpriseOwner());q.put("finance",menus&&access.roleCodes().contains("ROLE_FINANCE"));q.put("managed",scope.manager()?pages.managed():List.of());
  var out=pages.page(q);out.put("items",((List<Map<String,Object>>)out.get("items")).stream().map(this::decorate).toList());return out;
 }
 public List<Map<String,Object>> pendingForTodos(){var result=new ArrayList<Map<String,Object>>();int page=1;while(true){var batch=page(page,100,"","","todo");var items=(List<Map<String,Object>>)batch.get("items");result.addAll(items);if((long)page*100>=((Number)batch.get("total")).longValue())return result;page++;}}
 public Map<String,Object> detail(Long id){var q=db.get(id);check(read(q),"报价单不存在或无查看权限");var out=decorate(q);out.put("events",db.events(id));return out;}
 public record Action(int expectedRevision,String note,Integer expectedRound){}
 @Transactional public Map<String,Object> submit(Long id,Action r){var q=locked(id,true);revision(q,r.expectedRevision());round(q,r.expectedRound());check(!expired(q)&&List.of("草稿","已驳回").contains(q.get("status")),"只有有效的草稿或驳回报价可以提交");note(r.note());var snapshot=engine.object(q.get("price_snapshot"));var quoted=json.convertValue(snapshot.get("quote"),Quote.class);boolean special=quoted.getItems().stream().anyMatch(i->i.getOriginalPrice().compareTo(i.getDealPrice())!=0);var rule=engine.rule("QUOTATION");var selected=new ArrayList<Map<String,Object>>();var used=new HashSet<Long>();
  boolean needs=true;
  if(needs)for(var level:engine.levels(rule.get("stages"))){if(!selected.isEmpty()&&quoted.getPayableAmount().compareTo(new BigDecimal(level.get("minAmount").toString()))<0)continue;String role=level.get("role").toString();var people=engine.candidates(role,Map.of("owner_id",q.get("owner_id")),access.employeeId(),used);check(!people.isEmpty(),"缺少符合部门范围且独立的报价审批人，请完善人员或规则");var person=people.get(0);used.add(id(person.get("id")));selected.add(new LinkedHashMap<>(Map.of("role",role,"approverId",person.get("id"),"approverName",person.get("name"),"status",selected.isEmpty()?"待处理":"待流转")));}
  db.nextRound(id);db.flow(id,needs?"待审批":"已批准",engine.encode(selected),engine.encode(rule),access.employeeId(),1);event(db.get(id),needs?"提交审批":"标准报价发布",r.note());return detail(id);}
 public record Decision(int expectedRevision,int expectedStep,boolean pass,String note,Integer expectedRound){}
 @Transactional public Map<String,Object> review(Long id,Decision r){var q=locked(id,false);revision(q,r.expectedRevision());round(q,r.expectedRound());check(canReview(q),"没有当前报价节点审批权限，不能自审或重复审批");note(r.note());int step=((Number)q.get("current_step")).intValue();check(step==r.expectedStep(),"审批已流转，请刷新");var nodes=nodes(q);var n=nodes.get(step-1);n.put("status",r.pass()?"已通过":"已驳回");n.put("reviewerId",access.employeeId());n.put("reviewedAt",LocalDateTime.now().toString());n.put("opinion",r.note());String state=!r.pass()?"已驳回":step==nodes.size()?"已批准":"待审批";if(state.equals("待审批"))nodes.get(step).put("status","待处理");db.flow(id,state,engine.encode(nodes),q.get("rule_snapshot").toString(),id(q.get("applicant_id")),state.equals("待审批")?step+1:step);event(db.get(id),r.pass()?"审批通过":"审批驳回",r.note());return detail(id);}
 @Transactional public Map<String,Object> withdraw(Long id,Action r){var q=locked(id,true);revision(q,r.expectedRevision());round(q,r.expectedRound());check("待审批".equals(q.get("status"))&&Objects.equals(id(q.get("applicant_id")),access.employeeId()),"仅申请人可撤回待审报价");note(r.note());db.flow(id,"草稿",q.get("steps").toString(),q.get("rule_snapshot").toString(),id(q.get("applicant_id")),((Number)q.get("current_step")).intValue());event(db.get(id),"撤回审批",r.note());return detail(id);}
 public record CustomerDecision(int expectedRevision,boolean accepted,String note,Integer expectedRound){}
 @Transactional public Map<String,Object> customerDecision(Long id,CustomerDecision r){var q=locked(id,true);revision(q,r.expectedRevision());round(q,r.expectedRound());check("已批准".equals(q.get("status"))&&!expired(q),"请先完成审批且确保报价有效");note(r.note());db.customerDecision(id,r.accepted()?"客户已接受":"客户已拒绝",r.note());event(db.get(id),r.accepted()?"登记客户接受":"登记客户拒绝",r.note());return detail(id);}
 @Transactional public Long convert(Long id,Action r){var q=locked(id,true);revision(q,r.expectedRevision());round(q,r.expectedRound());if(q.get("order_id")!=null)return id(q.get("order_id"));check("客户已接受".equals(q.get("status"))&&!expired(q),"只有客户接受且有效的报价可以转单");note(r.note());var snap=engine.object(q.get("price_snapshot"));for(var old:engine.levels(snap.get("products"))){var current=db.product(id(old.get("id")));check(current!=null&&"在售".equals(current.get("status")),"商品已下架，请重新报价");check(new BigDecimal(old.get("price").toString()).compareTo((BigDecimal)current.get("price"))==0&&Objects.equals(old.get("unit"),current.get("unit"))&&Objects.equals(old.get("spec"),current.get("spec")),"商品价格、单位或规格已变化，请保留原报价并创建新报价重新确认");}
  Long order=pricing.createFromQuotation(id);db.converted(id,order);event(db.get(id),"转为订单",r.note()+"；订单ID："+order);return order;}
}
