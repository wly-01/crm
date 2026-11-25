package com.crm.pricing;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper public interface CustomerPriceMapper {
 @Insert("""
 INSERT IGNORE INTO crm_customer_price_history(order_id,source_log_id,line_no,customer_id,product_id,product_name,unit,bundle_name,quantity,original_price,deal_price,payable_amount,recorded_at)
 SELECT o.id,l.id,ROW_NUMBER() OVER(ORDER BY i.id),o.customer_id,i.product_id,i.product_name,i.unit,i.bundle_name,i.quantity,i.original_price,i.deal_price,i.payable_amount,l.created_at
 FROM crm_sales_order o JOIN crm_order_item i ON i.order_id=o.id JOIN crm_order_price_log l ON l.id=(SELECT MAX(id) FROM crm_order_price_log WHERE order_id=o.id)
 WHERE o.id=#{id} AND o.status='已确认'
 """) void capture(Long id);
 @Select("""
 SELECT h.*,o.order_no,o.owner_id,o.status,fin.returned_amount,l.reason,
 COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(o.request_json,'$.orderDate')),'null'),DATE_FORMAT(o.created_at,'%Y-%m-%d')) order_date,
 h.source_log_id=(SELECT MAX(v.source_log_id) FROM crm_customer_price_history v WHERE v.order_id=h.order_id) current_version
 FROM crm_customer_price_history h JOIN crm_sales_order o ON o.id=h.order_id JOIN crm_order_financial fin ON fin.id=o.id JOIN crm_order_price_log l ON l.id=h.source_log_id
 WHERE h.customer_id=#{customer} ORDER BY order_date DESC,o.confirmed_at DESC,h.source_log_id DESC,h.line_no
 """) List<Map<String,Object>> history(Long customer);
}
