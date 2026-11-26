package com.crm.assistant;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.pricing.CustomerPriceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service @RequiredArgsConstructor
public class AssistantCustomerService {
 private final JdbcTemplate db;private final BusinessAccess access;private final DataScope scope;private final CustomerPriceMapper prices;
 private void permit(){if(!access.allowed("/api/customers","GET"))throw new BusinessException("当前账号没有客户资料访问权限");}
 private void bounds(int page,int size){if(page<1||page>100000||size<1||size>50)throw new BusinessException("页码或每页条数无效");}
 public Map<String,Object> require(Long id){
  permit();scope.requireCustomer(id,false);
  var rows=db.queryForList("SELECT id,name,industry,level,contact,phone,owner_id,owner_name,in_pool,last_follow_time,remark,vip FROM crm_customer WHERE id=?",id);
  if(rows.isEmpty()||((Number)rows.get(0).get("in_pool")).intValue()!=0)throw new BusinessException("客户已进入公海或不可访问，请新建其他会话");
  return rows.get(0);
 }
 public Object search(String keyword,int page,int size){
  permit();bounds(page,size);if(keyword.length()>100)throw new BusinessException("搜索内容最多100字");
  var owners=db.queryForList("SELECT DISTINCT owner_id FROM crm_customer WHERE in_pool=0");
  var visible=new ArrayList<Object>();boolean nullVisible=false;
  for(var row:owners){Long owner=scope.number(row.get("owner_id"));if(scope.readCustomer(owner)){if(owner==null)nullVisible=true;else visible.add(owner);}}
  String ownerSql=visible.isEmpty()?"1=0":"owner_id IN ("+String.join(",",Collections.nCopies(visible.size(),"?"))+")";
  if(nullVisible)ownerSql="("+ownerSql+" OR owner_id IS NULL)";
  String where=" FROM crm_customer WHERE in_pool=0 AND ("+ownerSql+") AND (LOCATE(?,name)>0 OR LOCATE(?,COALESCE(contact,''))>0)";
  var args=new ArrayList<>(visible);args.add(keyword.trim());args.add(keyword.trim());
  long total=db.queryForObject("SELECT COUNT(*)"+where,Long.class,args.toArray());args.add(size);args.add((page-1)*size);
  var rows=db.queryForList("SELECT id,name,contact,owner_name,level"+where+" ORDER BY id DESC LIMIT ? OFFSET ?",args.toArray());
  return Map.of("items",rows,"total",total,"page",page,"pageSize",size);
 }
 public Object context(Long customer){var c=require(customer);return Map.of("customer",c,"contacts",db.queryForList("SELECT id,name,position,phone,email,is_main FROM crm_contact WHERE customer_id=? ORDER BY is_main DESC,id LIMIT 10",customer),"canReadPrices",access.allowed("/api/sales-orders","GET"));}
 public Object follows(Long customer,int page,int size){require(customer);bounds(page,size);long total=db.queryForObject("SELECT COUNT(*) FROM crm_follow WHERE customer_id=?",Long.class,customer);return Map.of("items",db.queryForList("SELECT f.id,f.method,f.content,f.owner_name,f.contact_person,f.follow_time,f.created_at,f.result,f.next_contact_at,f.lead_id,l.name AS origin_lead_name FROM crm_follow f LEFT JOIN crm_lead l ON l.id=f.lead_id WHERE f.customer_id=? ORDER BY COALESCE(f.follow_time,f.created_at) DESC,f.id DESC LIMIT ? OFFSET ?",customer,size,(page-1)*size),"total",total,"page",page,"pageSize",size);}
 public Object pricesPage(Long customer,int page,int size){require(customer);bounds(page,size);if(!access.allowed("/api/sales-orders","GET"))throw new BusinessException("当前账号没有订单及成交价访问权限");var args=new ArrayList<Object>();args.add(customer);String where=" FROM crm_customer_price_history h JOIN crm_sales_order o ON o.id=h.order_id JOIN crm_order_price_log l ON l.id=h.source_log_id WHERE h.customer_id=?";if(!scope.readOrder(null)){var owners=db.queryForList("SELECT DISTINCT owner_id FROM crm_sales_order WHERE customer_id=?",customer).stream().map(r->scope.number(r.get("owner_id"))).filter(Objects::nonNull).filter(scope::readOrder).toList();where+=owners.isEmpty()?" AND 1=0":" AND o.owner_id IN ("+String.join(",",Collections.nCopies(owners.size(),"?"))+")";args.addAll(owners);}long total=db.queryForObject("SELECT COUNT(*)"+where,Long.class,args.toArray());args.add(size);args.add((page-1)*size);return Map.of("items",db.queryForList("SELECT h.id,h.order_id,o.order_no,h.product_id,h.product_name,h.unit,h.quantity,h.deal_price,h.payable_amount,COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(o.request_json,'$.orderDate')),'null'),DATE_FORMAT(o.created_at,'%Y-%m-%d')) order_date,h.source_log_id=(SELECT MAX(v.source_log_id) FROM crm_customer_price_history v WHERE v.order_id=h.order_id) current_version,h.source_log_id,h.recorded_at,o.status,l.reason"+where+" ORDER BY order_date DESC,o.confirmed_at DESC,h.source_log_id DESC,h.line_no LIMIT ? OFFSET ?",args.toArray()),"total",total,"page",page,"pageSize",size,"pagination","database");}
 public Object prices(Long customer,int page,int size){
  require(customer);bounds(page,size);if(!access.allowed("/api/sales-orders","GET"))throw new BusinessException("当前账号没有订单及成交价访问权限");
  var rows=prices.history(customer).stream().filter(r->scope.readOrder(scope.number(r.get("owner_id")))).map(r->{var safe=new LinkedHashMap<String,Object>();for(String k:List.of("id","order_id","order_no","product_id","product_name","unit","quantity","deal_price","payable_amount","order_date","current_version","source_log_id","recorded_at","status","reason"))safe.put(k,r.get(k));return safe;}).toList();
  return Map.of("items",rows.stream().skip((long)(page-1)*size).limit(size).toList(),"total",rows.size(),"page",page,"pageSize",size,"pagination","filtered-history");
 }
}
