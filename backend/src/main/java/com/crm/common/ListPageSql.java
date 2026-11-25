package com.crm.common;
import java.util.*;
public class ListPageSql {
 private static String ids(String column,String key,Map<String,Object> q){Object value=q.get(key);if(value==null)return "1=1";var list=(List<?>)value;if(list.isEmpty())return "1=0";var parts=new ArrayList<String>();for(int i=0;i<list.size();i++)parts.add("#{"+key+"["+i+"]}");return column+" IN ("+String.join(",",parts)+")";}
 private static String match(String key,String... columns){return "("+String.join(" OR ",Arrays.stream(columns).map(c->"LOCATE(#{"+key+"},COALESCE("+c+",''))>0").toList())+")";}
 private static String from(Map<String,Object> q){return switch(q.get("kind").toString()){
 case "orders" -> "crm_sales_order o";
 case "returns" -> "crm_order_return r JOIN crm_sales_order o ON o.id=r.order_id";
 case "stock" -> "crm_product p";
 case "tickets" -> "crm_after_sales_ticket t JOIN crm_sales_order o ON o.id=t.order_id LEFT JOIN sys_employee e ON e.id=t.assignee_id JOIN sys_employee a ON a.id=t.applicant_id LEFT JOIN crm_order_return r ON r.id=t.return_id";
 case "quotes" -> "crm_quotation q JOIN crm_customer c ON c.id=q.customer_id JOIN sys_employee e ON e.id=q.owner_id";
 default -> throw new IllegalArgumentException("Invalid page kind");};}
 private static String where(Map<String,Object> q){var w=new ArrayList<String>();String kind=q.get("kind").toString();
 if(kind.equals("orders")||kind.equals("returns")||kind.equals("tickets"))w.add(ids("o.owner_id","owners",q));
 switch(kind){
 case "orders" -> {w.add("o.status='已确认'");w.add(match("keyword","o.order_no","o.customer_name"));if(!q.get("status").equals(""))w.add("o.fulfillment_status=#{status}");}
 case "returns" -> {w.add("r.status IN ('待收货','差异待审批')");w.add(match("keyword","r.return_no","o.order_no","o.customer_name","r.reason"));}
 case "stock" -> w.add(match("keyword","p.name"));
 case "tickets" -> {if(!Boolean.TRUE.equals(q.get("allTickets")))w.add("(t.assignee_id=#{employee} OR t.applicant_id=#{employee})");w.add(match("keyword","t.ticket_no","o.order_no","o.customer_name"));if(!q.get("status").equals(""))w.add("t.status=#{status}");}
 case "quotes" -> {w.add(ids("q.owner_id","owners",q));w.add(ids("c.owner_id","customerOwners",q));w.add(match("keyword","q.quotation_no","q.name","q.customer_name"));
 if(q.get("status").equals("已过期"))w.add("q.valid_until<CURRENT_DATE AND q.status<>'已转订单'");
 else if(!q.get("status").equals("")){w.add("q.status=#{status}");w.add("(q.valid_until>=CURRENT_DATE OR q.status='已转订单')");}
 String tab=q.get("tab").toString();
 if(tab.equals("mine"))w.add("q.applicant_id=#{employee}");
 if(tab.equals("done"))w.add("(COALESCE(JSON_CONTAINS(JSON_EXTRACT(q.steps,'$[*].reviewerId'),CAST(#{employee} AS JSON)),0)=1 OR EXISTS (SELECT 1 FROM crm_quotation_event handled WHERE handled.quotation_id=q.id AND handled.operator_id=#{employee} AND handled.action IN ('审批通过','审批驳回')))");
 if(tab.equals("todo")){
 w.add("q.status='待审批' AND q.valid_until>=CURRENT_DATE AND q.applicant_id<>#{employee}");
 String node="JSON_EXTRACT(q.steps,CONCAT('$[',q.current_step-1,']'))";
 w.add("CAST(JSON_UNQUOTE(JSON_EXTRACT("+node+",'$.approverId')) AS UNSIGNED)=#{employee}");
 w.add("COALESCE(JSON_CONTAINS(JSON_EXTRACT(q.steps,'$[*].reviewerId'),CAST(#{employee} AS JSON)),0)=0");
 if(!Boolean.TRUE.equals(q.get("admin"))){String role="JSON_UNQUOTE(JSON_EXTRACT("+node+",'$.role'))";var roles=new ArrayList<String>();
 if(Boolean.TRUE.equals(q.get("manager")))roles.add("("+role+"='MANAGER' AND "+ids("q.owner_id","managed",q)+")");
 if(Boolean.TRUE.equals(q.get("director")))roles.add(role+"='DIRECTOR'");if(Boolean.TRUE.equals(q.get("enterpriseOwner")))roles.add(role+"='OWNER'");if(Boolean.TRUE.equals(q.get("finance")))roles.add(role+"='FINANCE'");
 w.add(roles.isEmpty()?"1=0":"("+String.join(" OR ",roles)+")");}
 }
 }
 }
 return " WHERE "+String.join(" AND ",w);
 }
 public static String count(Map<String,Object> q){return "SELECT COUNT(*) FROM "+from(q)+where(q);}
 public static String rows(Map<String,Object> q){String cols=switch(q.get("kind").toString()){
 case "orders" -> "o.id,o.order_no,o.customer_name,o.owner_id,o.status,o.fulfillment_status,o.created_at,o.confirmed_at";
 case "returns" -> "r.id,r.order_id,r.return_no,r.status,r.reason,r.created_at,r.inspection_revision";
 case "stock" -> "p.id,p.name,p.unit,p.stock,p.reserved_stock,p.stock-p.reserved_stock available_stock,p.safety_stock";
 case "tickets" -> "t.*,o.order_no,o.customer_name,e.name assignee_name,a.name applicant_name,r.status return_status";
 case "quotes" -> "q.*,e.name owner_name";
 default -> throw new IllegalArgumentException();};String order=q.get("kind").equals("quotes")?"q.id":q.get("kind").equals("tickets")?"t.id":q.get("kind").equals("returns")?"r.id":q.get("kind").equals("stock")?"p.id":"o.id";
 return "SELECT "+cols+" FROM "+from(q)+where(q)+" ORDER BY "+order+" DESC LIMIT #{pageSize} OFFSET #{offset}";
 }
}
