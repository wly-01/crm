package com.crm.analytics;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;

/** 报表以当前责任人限定范围；历史金额保留业务单据的当前净额。 */
@Service @RequiredArgsConstructor
public class AnalyticsService {
 private final AnalyticsMapper db; private final DataScope scope; private final BusinessAccess access;
 static Long id(Object o){return o instanceof Number n?n.longValue():null;}
 static String str(Object o){return o==null?"":o.toString();}
 static BigDecimal money(Object o){return o==null?BigDecimal.ZERO:new BigDecimal(o.toString());}
 static LocalDate date(Object o){return o==null?null:LocalDate.parse(o.toString().substring(0,10));}
 static boolean within(Object o,LocalDate a,LocalDate b){LocalDate d=date(o);return d!=null&&!d.isBefore(a)&&!d.isAfter(b);}
 static boolean yes(Object o){return Boolean.TRUE.equals(o)||"1".equals(str(o));}
 static Map<String,Object> row(Object... pairs){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)m.put(pairs[i].toString(),pairs[i+1]==null?"":pairs[i+1]);return m;}
 static BigDecimal sum(List<Map<String,Object>> rows,String key){return rows.stream().map(r->money(r.get(key))).reduce(BigDecimal.ZERO,BigDecimal::add);}
 static Map<String,Object> metric(String key,String label,Object value,String format){return row("key",key,"label",label,"value",value,"format",format);}
 @Transactional(readOnly=true)
 public Map<String,Object> report(String kind,LocalDate start,LocalDate end,Long department,Long owner,String selected,String group,String value){
  if(!List.of("customer","follow","funnel","payment").contains(kind))throw new BusinessException("分析类型不存在");
  if(!access.allowed("/api/analytics/"+kind,"GET"))throw new BusinessException("没有此分析权限");
  String source=kind.equals("funnel")?"leads":kind.equals("payment")?"sales-orders":"customers";
  if(!access.allowed("/api/"+source,"GET"))throw new BusinessException("没有来源数据的查看权限");
  LocalDate today=LocalDate.now(),a=start==null?today.withDayOfMonth(1):start,b=end==null?today:end;
  if(a.isAfter(b)||b.isAfter(today)||a.isBefore(today.minusYears(20)))throw new BusinessException("请选择最近20年内、不晚于今天的有效日期范围");
  var employees=db.employees();var departments=db.departments();Map<Long,Map<String,Object>> em=new HashMap<>();employees.forEach(e->em.put(id(e.get("id")),e));
  Map<Long,String> dn=new HashMap<>();departments.forEach(d->dn.put(id(d.get("id")),str(d.get("name"))));
  Set<Long> subtree=new HashSet<>();if(department!=null){subtree.add(department);boolean changed;do{changed=false;for(var d:departments)if(subtree.contains(id(d.get("parent_id"))))changed|=subtree.add(id(d.get("id")));}while(changed);}
  java.util.function.Predicate<Long> filter=o->(owner==null||Objects.equals(owner,o))&&(department==null||em.containsKey(o)&&subtree.contains(id(em.get(o).get("department_id"))));
  java.util.function.Function<Long,String> name=o->em.containsKey(o)?str(em.get(o).get("name")):"未分配";
  java.util.function.Function<Long,String> dept=o->em.containsKey(o)?dn.getOrDefault(id(em.get(o).get("department_id")),"未分配部门"):"未分配部门";
  List<Map<String,Object>> customers=db.customers().stream().filter(c->!yes(c.get("in_pool"))&&scope.readCustomer(id(c.get("owner_id")))&&date(c.get("created_at"))!=null&&(kind.equals("funnel")||!date(c.get("created_at")).isAfter(b))).toList();
  boolean orderAccess=access.allowed("/api/sales-orders","GET"),customerAccess=access.allowed("/api/customers","GET");
  List<Map<String,Object>> orders=db.orders().stream().filter(o->orderAccess&&scope.readOrder(id(o.get("owner_id")))).toList();
  List<Map<String,Object>> leads=kind.equals("funnel")?db.leads().stream().filter(l->yes(l.get("in_pool"))?scope.publicPool()&&(access.operator()||"无人跟进超期".equals(l.get("pool_reason"))):access.canReadLead(id(l.get("owner_id")))).toList():List.of();
  Set<Long> permittedOwners=new HashSet<>();(kind.equals("funnel")?leads:kind.equals("payment")?orders:customers).forEach(r->{Long o=id(r.get("owner_id"));if(o!=null)permittedOwners.add(o);});
  List<Map<String,Object>> ownerOptions=employees.stream().filter(e->permittedOwners.contains(id(e.get("id")))).map(e->row("id",e.get("id"),"label",e.get("name")+" / "+e.get("employee_no"))).toList();
  Set<Long> allowedDepartments=new HashSet<>();employees.stream().filter(e->permittedOwners.contains(id(e.get("id")))).forEach(e->allowedDepartments.add(id(e.get("department_id"))));
  boolean more;do{more=false;for(var d:departments)if(allowedDepartments.contains(id(d.get("id")))&&id(d.get("parent_id"))!=null)more|=allowedDepartments.add(id(d.get("parent_id")));}while(more);
  var departmentOptions=departments.stream().filter(d->allowedDepartments.contains(id(d.get("id")))).map(d->row("id",d.get("id"),"label",d.get("name"))).toList();
  List<Map<String,Object>> rows=new ArrayList<>(),metrics=new ArrayList<>(),charts=new ArrayList<>();List<String> notes=new ArrayList<>();
  notes.add("时间按服务器本地日期计算；部门和负责人按当前归属筛选，且始终受当前账号的数据权限限制。");
  if(kind.equals("customer")){
   for(var c:customers){Long cid=id(c.get("id")),oid=id(c.get("owner_id"));if(!filter.test(oid))continue;
    var history=orders.stream().filter(o->Objects.equals(cid,id(o.get("customer_id")))&&"已确认".equals(o.get("status"))&&date(o.get("confirmed_at"))!=null&&!date(o.get("confirmed_at")).isAfter(b)).sorted(Comparator.comparing(o->str(o.get("confirmed_at")))).toList();
    var period=history.stream().filter(o->within(o.get("confirmed_at"),a,b)).toList();List<String> keys=new ArrayList<>(List.of("stock","net"));if(within(c.get("created_at"),a,b))keys.add("new");if(yes(c.get("vip")))keys.add("vip");if(!history.isEmpty()&&within(history.get(0).get("confirmed_at"),a,b))keys.add("first");if(history.size()>1&&history.subList(1,history.size()).stream().anyMatch(o->within(o.get("confirmed_at"),a,b)))keys.add("repeat");
    rows.add(row("id",cid,"type","客户","name",c.get("name"),"owner",name.apply(oid),"department",dept.apply(oid),"level",c.get("level"),"vip",yes(c.get("vip"))?"VIP":"普通客户","eventAt",c.get("created_at"),"count",period.size(),"net",sum(period,"net_amount"),"last",history.isEmpty()?"":history.get(history.size()-1).get("confirmed_at"),"keys",keys,"path","/customer/detail/"+cid));
   }
   for(var def:List.of(new String[]{"stock","当前客户数"},new String[]{"new","期间新增客户"},new String[]{"vip","当前VIP客户"},new String[]{"first","期间首次成交客户"},new String[]{"repeat","期间复购客户"}))metrics.add(metric(def[0],def[1],count(rows,def[0]),"number"));
   metrics.add(metric("net","期间订单当前净销售额",sum(rows,"net"),"money"));charts.add(chart(rows,"level","客户等级分布","count"));charts.add(chart(rows,"owner","期间净销售额（按当前负责人）","net"));
   notes.add("客户存量为当前非公海且建档日期不晚于截止日的客户，不是历史快照。首次成交和复购依据当前可见的已确认订单；净销售额扣除这些订单已验收的退货，后续退货会更新历史净额。");
  }else if(kind.equals("follow")){
   Map<Long,Map<String,Object>> cm=new HashMap<>();customers.stream().filter(c->filter.test(id(c.get("owner_id")))).forEach(c->cm.put(id(c.get("id")),c));
   for(var f:db.follows()){var c=cm.get(id(f.get("customer_id")));if(c==null||!within(f.get("created_at"),a,b))continue;Long oid=id(c.get("owner_id"));rows.add(row("id",f.get("id"),"type","跟进记录","name",c.get("name"),"owner",name.apply(oid),"department",dept.apply(oid),"actor",f.get("owner_name"),"method",f.get("method"),"content",f.get("content"),"eventAt",f.get("created_at"),"day",str(f.get("created_at")).substring(0,10),"next",f.get("next_contact_at"),"customerId",c.get("id"),"keys",List.of("follow"),"path","/customer/detail/"+c.get("id")));
   }
   long touched=rows.stream().map(r->r.get("customerId")).distinct().count();metrics.add(metric("follow","期间实际跟进次数",rows.size(),"number"));metrics.add(metric("follow","期间跟进客户数",touched,"number"));metrics.add(metric("follow","客户跟进覆盖率",cm.isEmpty()?null:100.0*touched/cm.size(),"percent"));
   charts.add(chart(rows,"day","每日跟进次数","count"));charts.add(chart(rows,"method","跟进方式分布","count"));notes.add("按客户当前负责人统计，执行人另列；提醒调整不计入跟进。覆盖率＝期间有实际跟进的客户数 ÷ 当前可见客户数，零客户时不计算比率。历史缺失执行人保持空白。");
  }else if(kind.equals("funnel")){
   Map<Long,Map<String,Object>> cm=new HashMap<>();customers.stream().filter(c->customerAccess).forEach(c->cm.put(id(c.get("id")),c));
   for(var l:leads){Long oid=id(l.get("owner_id"));if(!filter.test(oid)||!within(l.get("created_at"),a,b))continue;Long cid=id(l.get("converted_customer_id"));boolean converted="已转化".equals(l.get("status")),linked=converted&&cm.containsKey(cid);
    var downstream=linked?orders.stream().filter(o->Objects.equals(cid,id(o.get("customer_id")))&&!"已取消".equals(o.get("status"))&&str(o.get("created_at")).compareTo(str(l.get("converted_at")))>=0).toList():List.<Map<String,Object>>of();
    List<String> keys=new ArrayList<>(List.of("lead","conversionRate"));if(converted||"已联系".equals(l.get("status"))||l.get("contacted_at")!=null)keys.add("contact");if(linked)keys.add("converted");if(!downstream.isEmpty())keys.add("order");if(downstream.stream().anyMatch(o->"已确认".equals(o.get("status"))))keys.add("confirmed");if(converted&&!linked)keys.add("unlinked");
    rows.add(row("id",l.get("id"),"type","线索","name",l.get("name"),"owner",name.apply(oid),"department",dept.apply(oid),"status",l.get("status"),"eventAt",l.get("created_at"),"contactedAt",l.get("contacted_at"),"convertedAt",l.get("converted_at"),"link",linked?"已关联客户":"未关联或超出当前范围","stage",keys.contains("confirmed")?"已成交":keys.contains("order")?"已下单":linked?"已转客户":keys.contains("contact")?"已联系/已转化":"新线索","keys",keys,"path",linked?"/customer/detail/"+cid:"/clue/lead","keyword",l.get("name")));
   }
   List<Map<String,Object>> stages=new ArrayList<>();for(var def:List.of(new String[]{"lead","新增线索"},new String[]{"contact","已联系或已转化"},new String[]{"converted","可追溯转客户"},new String[]{"order","产生有效订单"},new String[]{"confirmed","订单已确认"})){long n=count(rows,def[0]);metrics.add(metric(def[0],def[1],n,"number"));stages.add(row("key",def[0],"label",def[1],"value",n));}metrics.add(metric("conversionRate","线索成交率",rows.isEmpty()?null:100.0*count(rows,"confirmed")/rows.size(),"percent"));metrics.add(metric("unlinked","转化未能追溯",count(rows,"unlinked"),"number"));charts.add(row("title","同批线索当前转化漏斗","field","keys","type","funnel","rows",stages));
   notes.add("漏斗以期间新建的同一批线索为基础，展示截至现在的转化结果，不混用订单期间总量。直接转客户计入已联系或已转化。旧线索没有客户关联和真实转化时间，不按名称推断，因此不会计入后续订单阶段；未关联也可能表示客户已超出权限范围。");
  }else{
   var visible=orders.stream().filter(o->filter.test(id(o.get("owner_id")))).toList();Map<Long,Map<String,Object>> om=new HashMap<>();visible.forEach(o->om.put(id(o.get("id")),o));
   for(var o:visible)if("已确认".equals(o.get("status"))&&within(o.get("confirmed_at"),a,b))rows.add(paymentRow(o,"确认订单",o.get("confirmed_at"),o.get("payable_amount"),o.get("returned_amount"),o.get("net_amount"),0,0,0,o.get("outstanding_amount"),List.of("sales"),name,dept));
   for(var r:db.receipts()){var o=om.get(id(r.get("order_id")));if(o!=null&&within(r.get("received_date"),a,b))rows.add(paymentRow(o,"实际回款",r.get("received_date"),0,0,0,r.get("amount"),0,0,0,List.of("received"),name,dept));}
   for(var r:db.refunds()){var o=om.get(id(r.get("order_id")));if(o!=null&&within(r.get("created_at"),a,b))rows.add(paymentRow(o,"退货结算",r.get("created_at"),0,0,0,0,r.get("amount"),r.get("credit_amount"),0,List.of("refund"),name,dept));}
   for(var d:List.of(new String[]{"gross","期间确认原成交额","sales"},new String[]{"returned","上述订单已验收退货","sales"},new String[]{"net","上述订单当前净销售额","sales"},new String[]{"outstanding","上述订单当前未收","sales"},new String[]{"received","期间实际回款","received"},new String[]{"refund","期间实际退款","refund"},new String[]{"credit","期间冲减欠款","refund"}))metrics.add(metric(d[2],d[1],sum(rows,d[0]),"money"));
   charts.add(chart(rows.stream().filter(r->"实际回款".equals(r.get("type"))).toList(),"day","每日实际回款","received"));charts.add(chart(rows.stream().filter(r->"确认订单".equals(r.get("type"))).toList(),"name","期间订单当前净销售额（按客户）","net"));
   notes.add("销售按确认日期归期；回款按实际收款日期，退款按登记日期归期，可含以前期间订单。退货与未收为当前值，不是期末快照。旧合同累计回款缺少逐笔日期，未并入本报表，仍可在回款管理查看。");
  }
  List<Map<String,Object>> filtered=rows.stream().filter(r->selected==null||((List<?>)r.get("keys")).contains(selected)).filter(r->{if(group==null||value==null)return true;Object v=r.get(group);return v instanceof List<?> list?list.contains(value):Objects.equals(str(v).isBlank()?"未填写":str(v),value);}).toList();
  return row("kind",kind,"start",a,"end",b,"generatedAt",LocalDateTime.now(),"metrics",metrics,"charts",charts,"rows",filtered,"notes",notes,"filters",row("owners",ownerOptions,"departments",departmentOptions));
 }
 static long count(List<Map<String,Object>> rows,String key){return rows.stream().filter(r->((List<?>)r.get("keys")).contains(key)).count();}
 static Map<String,Object> chart(List<Map<String,Object>> rows,String field,String title,String amount){Map<String,BigDecimal> grouped=new TreeMap<>();for(var r:rows)grouped.merge(str(r.get(field)).isBlank()?"未填写":str(r.get(field)),amount.equals("count")?BigDecimal.ONE:money(r.get(amount)),BigDecimal::add);return row("title",title,"field",field,"type","bar","rows",grouped.entrySet().stream().map(e->row("key",e.getKey(),"label",e.getKey(),"value",e.getValue())).toList());}
 static Map<String,Object> paymentRow(Map<String,Object> o,String type,Object at,Object gross,Object returned,Object net,Object received,Object refund,Object credit,Object outstanding,List<String> keys,java.util.function.Function<Long,String> name,java.util.function.Function<Long,String> dept){Long oid=id(o.get("owner_id"));return row("id",o.get("id"),"type",type,"name",o.get("customer_name"),"orderNo",o.get("order_no"),"owner",name.apply(oid),"department",dept.apply(oid),"eventAt",at,"day",str(at).substring(0,10),"gross",gross,"returned",returned,"net",net,"received",received,"refund",refund,"credit",credit,"outstanding",outstanding,"keys",keys,"path","/order/sales","orderId",o.get("id"));}
}
