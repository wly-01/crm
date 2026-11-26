package com.crm.assistant;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.pricing.PricingService;
import com.crm.quotation.QuotationService;
import com.fasterxml.jackson.databind.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service @RequiredArgsConstructor
public class AssistantQuotationService {
 private final JdbcTemplate db;private final AssistantService sessions;private final BusinessAccess access;
 private final DataScope scope;private final PricingService pricing;private final QuotationService quotations;private final ObjectMapper json;
 public record Prepare(String runKey,String name,LocalDate quotationDate,LocalDate validUntil,List<QuotationService.Line> items,String reason,String remark){}
 public record Confirmation(int expectedVersion,boolean confirmed){}
 private void check(boolean ok,String why){if(!ok)throw new BusinessException(why);}
 private long id(Object value){return ((Number)value).longValue();}
 private String encode(Object value){try{return json.writeValueAsString(value);}catch(Exception e){throw new BusinessException("报价数据格式无效");}}
 private Map<String,Object> object(Object value){try{return json.readValue(value.toString(),Map.class);}catch(Exception e){throw new BusinessException("报价快照格式无效");}}
 private Object sorted(Object value){if(value instanceof Map<?,?> map){var out=new TreeMap<String,Object>();map.forEach((k,v)->out.put(k.toString(),sorted(v)));return out;}if(value instanceof List<?> list)return list.stream().map(this::sorted).toList();return value;}
 private String hash(Object value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(encode(sorted(value)).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new BusinessException("报价校验失败");}}
 private Long customer(Long sid,boolean write){Long cid=sessions.linkedCustomer(sid);check(access.allowed("/api/quotations",write?"POST":"GET"),"当前账号没有报价权限");if(write){check(pricing.canOrder(),"当前账号不能准备或保存报价");scope.requireCustomer(cid,true);}return cid;}
 private void bounds(int page,int size){check(page>0&&page<=100000&&size>0&&size<=30,"分页参数无效");}
 public Map<String,Object> capabilities(Long sid){Long cid=sessions.linkedCustomer(sid);Long owner=db.queryForObject("SELECT owner_id FROM crm_customer WHERE id=?",Long.class,cid);return Map.of("canReadQuotations",access.allowed("/api/quotations","GET"),"canPrepareQuotations",access.allowed("/api/quotations","POST")&&pricing.canOrder()&&scope.writeCustomer(owner));}
 public Object list(Long sid,int page,int size){
  Long cid=customer(sid,false);bounds(page,size);
  var owners=db.queryForList("SELECT DISTINCT owner_id FROM crm_quotation WHERE customer_id=?",cid).stream().map(r->scope.number(r.get("owner_id"))).filter(scope::readOrder).toList();
  if(owners.isEmpty())return Map.of("items",List.of(),"total",0,"page",page,"pageSize",size);
  String where=" FROM crm_quotation q JOIN sys_employee e ON e.id=q.owner_id WHERE q.customer_id=? AND q.owner_id IN ("+String.join(",",Collections.nCopies(owners.size(),"?"))+")";
  var args=new ArrayList<Object>();args.add(cid);args.addAll(owners);long total=db.queryForObject("SELECT COUNT(*)"+where,Long.class,args.toArray());args.add(size);args.add((page-1)*size);
  return Map.of("items",db.queryForList("SELECT q.id,q.quotation_no,q.name,q.revision,q.status,q.amount,q.quotation_date,q.valid_until,e.name AS owner_name"+where+" ORDER BY q.id DESC LIMIT ? OFFSET ?",args.toArray()),"total",total,"page",page,"pageSize",size);
 }
 public Object detail(Long sid,Long qid,Integer revision){
  Long cid=customer(sid,false);var current=quotations.detail(qid);check(cid.equals(scope.number(current.get("customer_id"))),"报价不属于当前会话客户");
  int latest=((Number)current.get("revision")).intValue();int selected=revision==null?latest:revision;check(selected>=1&&selected<=latest,"报价版本无效");
  Map<String,Object> source=current;
  if(selected!=latest){var events=db.queryForList("SELECT snapshot FROM crm_quotation_event WHERE quotation_id=? AND revision=? AND action='修订前归档' ORDER BY id DESC LIMIT 1",qid,selected);check(!events.isEmpty(),"历史报价快照不存在");source=object(events.get(0).get("snapshot"));}
  Object snapshotValue=selected==latest?source.get("snapshot"):source.get("price_snapshot");Map<String,Object> snapshot=snapshotValue instanceof Map<?,?>?(Map<String,Object>)snapshotValue:object(snapshotValue);
  var view=new LinkedHashMap<String,Object>();for(String k:List.of("id","quotation_no","name","status","amount","quotation_date","valid_until","remark","special_reason"))view.put(k,source.get(k));
  view.put("owner_name",current.get("owner_name"));view.put("revision",selected);view.put("currentRevision",latest);view.put("historical",selected!=latest);view.put("snapshot",snapshot);
  var versions=db.queryForList("SELECT DISTINCT revision FROM crm_quotation_event WHERE quotation_id=? AND action='修订前归档' ORDER BY revision DESC",qid);
  versions.add(0,Map.of("revision",latest));view.put("versions",versions);
  view.put("currentInventory",access.allowed("/api/products","GET")?inventory(snapshot):List.of());view.put("inventoryQueriedAt",LocalDateTime.now().toString());return view;
 }
 private List<Map<String,Object>> inventory(Map<String,Object> snapshot){
  var quote=(Map<?,?>)snapshot.get("quote");var items=(List<Map<String,Object>>)quote.get("items");var out=new ArrayList<Map<String,Object>>();
  for(var item:items){var rows=db.queryForList("SELECT id AS productId,status,stock-reserved_stock AS availableStock,price AS currentPrice FROM crm_product WHERE id=?",item.get("productId"));if(!rows.isEmpty())out.add(rows.get(0));}return out;
 }
 private QuotationService.Request request(Long cid,Prepare r){return new QuotationService.Request(cid,r.name(),r.quotationDate()==null?LocalDate.now():r.quotationDate(),r.validUntil(),r.items(),r.reason(),r.remark(),0);}
 private QuotationService.Request stored(Map<String,Object> p){try{return json.readValue(p.get("request_json").toString(),QuotationService.Request.class);}catch(Exception e){throw new BusinessException("方案请求无效");}}
 private Map<String,Object> lockedSession(Long sid){var rows=db.queryForList("SELECT * FROM crm_ai_session WHERE id=? AND employee_id=? AND archived=0 FOR UPDATE",sid,access.employeeId());check(!rows.isEmpty(),"会话已归档或不可访问");return rows.get(0);}
 private Map<String,Object> lockedProposal(Long sid,Long pid){var rows=db.queryForList("SELECT * FROM crm_ai_quote_proposal WHERE session_id=? AND id=? FOR UPDATE",sid,pid);check(!rows.isEmpty(),"建议方案不存在");return rows.get(0);}
 private Map<String,Object> preview(QuotationService.Request r){
  scope.requireCustomer(r.customerId(),true);
  check(r.items()!=null&&!r.items().isEmpty()&&r.items().size()<=100,"请选择1至100条商品");
  check(r.items().stream().allMatch(Objects::nonNull),"商品明细不能为空");
  var ids=r.items().stream().map(QuotationService.Line::productId).filter(Objects::nonNull).sorted().distinct().toList();
  for(Long pid:ids)db.queryForList("SELECT id FROM crm_product WHERE id=? FOR UPDATE",pid);
  return quotations.preview(r);
 }
 private Map<String,Object> publicPreview(Map<String,Object> row){
  var snap=object(row.get("snapshot"));var q=(Map<String,Object>)snap.get("quote");var products=(List<Map<String,Object>>)snap.get("products");
  var warnings=new ArrayList<String>();for(var item:(List<Map<String,Object>>)q.get("items")){var p=products.stream().filter(x->id(x.get("id"))==id(item.get("productId"))).findFirst().orElseThrow();Object stock=p.get("available_stock");if(stock==null)warnings.add(p.get("name")+"：库存未知，需要人工确认");else if(((Number)stock).longValue()<((Number)item.get("quantity")).longValue())warnings.add(p.get("name")+"：当前可用库存不足，不能据此承诺交期");}
  return Map.of("snapshot",snap,"amount",q.get("payableAmount"),"warnings",warnings,"calculatedAt",LocalDateTime.now().toString());
 }
 private String fingerprint(Map<String,Object> built){return hash(Map.of("request",object(built.get("request")),"snapshot",object(built.get("snapshot"))));}
 private Map<String,Object> decorate(Map<String,Object> row){var out=new LinkedHashMap<>(row);out.put("preview",object(row.get("preview_json")));out.put("request",object(row.get("request_json")));out.remove("run_key");out.remove("request_hash");out.remove("fingerprint");out.remove("request_json");out.remove("preview_json");return out;}
 private void action(Map<String,Object> proposal,String name,Object reference){db.update("INSERT INTO crm_ai_event(turn_id,payload) VALUES(?,?)",proposal.get("turn_id"),encode(Map.of("kind","action","name",name,"status","成功","proposalId",proposal.get("id"),"reference",reference)));}
 @Transactional public Object prepare(Long sid,Prepare r){
  Long cid=customer(sid,true);var session=lockedSession(sid);check(r.runKey()!=null&&Objects.equals(session.get("run_key"),r.runKey())&&((Number)session.get("busy")).intValue()==1,"本轮已停止或失效，不能继续准备方案");
  var canonical=request(cid,r);String requestHash=hash(object(encode(canonical)));
  var old=db.queryForList("SELECT * FROM crm_ai_quote_proposal WHERE session_id=? AND run_key=? AND request_hash=?",sid,r.runKey(),requestHash);if(!old.isEmpty())return decorate(old.get(0));
  var built=preview(canonical);Long turn=db.queryForObject("SELECT id FROM crm_ai_turn WHERE session_id=? AND status='running' ORDER BY id DESC LIMIT 1",Long.class,sid);
  db.update("INSERT INTO crm_ai_quote_proposal(session_id,turn_id,run_key,request_hash,request_json,preview_json,fingerprint) VALUES(?,?,?,?,?,?,?)",sid,turn,r.runKey(),requestHash,built.get("request"),encode(publicPreview(built)),fingerprint(built));
  return decorate(db.queryForMap("SELECT * FROM crm_ai_quote_proposal WHERE session_id=? AND run_key=? AND request_hash=?",sid,r.runKey(),requestHash));
 }
 public Object proposals(Long sid,int page,int size){customer(sid,false);bounds(page,size);long total=db.queryForObject("SELECT COUNT(*) FROM crm_ai_quote_proposal WHERE session_id=?",Long.class,sid);return Map.of("items",db.queryForList("SELECT * FROM crm_ai_quote_proposal WHERE session_id=? ORDER BY id DESC LIMIT ? OFFSET ?",sid,size,(page-1)*size).stream().map(this::decorate).toList(),"total",total,"page",page,"pageSize",size);}
 @Transactional public Object refresh(Long sid,Long pid,Confirmation c){customer(sid,true);lockedSession(sid);var p=lockedProposal(sid,pid);check("pending".equals(p.get("status"))&&((Number)p.get("version")).intValue()==c.expectedVersion(),"建议方案状态或版本已变化，请刷新列表");var built=preview(stored(p));db.update("UPDATE crm_ai_quote_proposal SET preview_json=?,fingerprint=?,version=version+1 WHERE id=?",encode(publicPreview(built)),fingerprint(built),pid);action(p,"人工重新核价",c.expectedVersion()+1);return decorate(lockedProposal(sid,pid));}
 @Transactional public Object confirm(Long sid,Long pid,Confirmation c){
  Long cid=customer(sid,true);lockedSession(sid);var p=lockedProposal(sid,pid);check(c.confirmed(),"请先核对并明确确认完整方案");check(((Number)p.get("version")).intValue()==c.expectedVersion(),"预览版本已变化，请重新核对");
  if("saved".equals(p.get("status")))return quotations.detail(scope.number(p.get("quotation_id")));
  check("pending".equals(p.get("status")),"当前方案不可保存");var request=stored(p);check(cid.equals(request.customerId()),"方案客户不匹配");var built=preview(request);check(fingerprint(built).equals(p.get("fingerprint")),"商品价格、规格或库存已变化，请重新核价并确认");
  var quote=quotations.save(null,request);db.update("UPDATE crm_ai_quote_proposal SET status='saved',quotation_id=? WHERE id=?",quote.get("id"),pid);action(p,"人工保存报价草稿",quote.get("id"));return quote;
 }
}
