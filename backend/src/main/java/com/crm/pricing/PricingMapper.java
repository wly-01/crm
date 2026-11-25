package com.crm.pricing;
import org.apache.ibatis.annotations.*;
import java.util.*;
import java.math.BigDecimal;
import com.crm.pricing.PricingModels.Item;

@Mapper
public interface PricingMapper {
 @Select("SELECT id,body FROM (SELECT id,JSON_OBJECT('id',id,'name',name,'benefitCode',benefit_code,'type',type,'audience',audience,'customerIds',customer_ids,'productIds',product_ids,'categories',categories,'rate',rate,'thresholdAmount',threshold_amount,'reduction',reduction,'specialPrice',special_price,'startsAt',DATE_FORMAT(starts_at,'%Y-%m-%dT%H:%i:%s'),'endsAt',DATE_FORMAT(ends_at,'%Y-%m-%dT%H:%i:%s'),'stackable',IF(stackable,TRUE,FALSE),'enabled',IF(enabled,TRUE,FALSE)) body FROM crm_promotion) x ORDER BY id DESC")
 List<Map<String,Object>> promotions();
 @Insert("INSERT INTO crm_promotion(name,type,audience,customer_ids,product_ids,categories,rate,threshold_amount,reduction,special_price,starts_at,ends_at,stackable,enabled) VALUES(#{p.name},#{p.type},#{p.audience},#{customers},#{products},#{categories},#{p.rate},#{p.thresholdAmount},#{p.reduction},#{p.specialPrice},#{p.startsAt},#{p.endsAt},#{p.stackable},#{p.enabled})")
 void insertPromotion(@Param("p") PricingModels.Promotion p,String customers,String products,String categories);
 @Update("UPDATE crm_promotion SET name=#{p.name},type=#{p.type},audience=#{p.audience},customer_ids=#{customers},product_ids=#{products},categories=#{categories},rate=#{p.rate},threshold_amount=#{p.thresholdAmount},reduction=#{p.reduction},special_price=#{p.specialPrice},starts_at=#{p.startsAt},ends_at=#{p.endsAt},stackable=#{p.stackable},enabled=#{p.enabled} WHERE id=#{p.id}")
 int updatePromotion(@Param("p") PricingModels.Promotion p,String customers,String products,String categories);
 @Delete("DELETE FROM crm_promotion WHERE id=#{id}") void deletePromotion(Long id);
 @Select("SELECT id,name,price,items,enabled FROM crm_bundle ORDER BY id DESC") List<Map<String,Object>> bundles();
 @Insert("INSERT INTO crm_bundle(name,price,items,enabled) VALUES(#{b.name},#{b.price},#{items},#{b.enabled})") void insertBundle(@Param("b") PricingModels.Bundle b,String items);
 @Update("UPDATE crm_bundle SET name=#{b.name},price=#{b.price},items=#{items},enabled=#{b.enabled} WHERE id=#{b.id}") int updateBundle(@Param("b") PricingModels.Bundle b,String items);
 @Delete("DELETE FROM crm_bundle WHERE id=#{id}") void deleteBundle(Long id);
 @Select("SELECT id,name,vip,owner_id AS ownerId FROM crm_customer WHERE id=#{id}") Map<String,Object> customer(Long id);
 @Select("SELECT id,name,vip FROM crm_customer WHERE in_pool=0 ORDER BY id DESC") List<Map<String,Object>> customers();
 @Update("UPDATE crm_customer SET vip=#{vip} WHERE id=#{id}") int vip(Long id,boolean vip);
 @Select("SELECT o.*,COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(o.request_json,'$.orderDate')),'null'),DATE_FORMAT(o.created_at,'%Y-%m-%d')) AS order_date,l.contract_id,c.contract_no,c.status AS contract_status,c.owner_id AS contract_owner_id,EXISTS(SELECT 1 FROM crm_order_return pr WHERE pr.order_id=o.id AND pr.status<>'已驳回') return_price_locked,COALESCE((SELECT r.status FROM crm_order_return r WHERE r.order_id=o.id ORDER BY r.id DESC LIMIT 1),'无退货') return_status FROM crm_order_financial o LEFT JOIN crm_order_contract l ON l.order_id=o.id LEFT JOIN crm_contract c ON c.id=l.contract_id ORDER BY o.id DESC") List<Map<String,Object>> orders();
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("SELECT o.*,COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(o.request_json,'$.orderDate')),'null'),DATE_FORMAT(o.created_at,'%Y-%m-%d')) AS order_date,l.contract_id,c.contract_no,c.status AS contract_status,c.owner_id AS contract_owner_id FROM crm_sales_order o LEFT JOIN crm_order_contract l ON l.order_id=o.id LEFT JOIN crm_contract c ON c.id=l.contract_id WHERE o.id=#{id}") Map<String,Object> order(Long id);
 @Select("SELECT * FROM crm_order_item WHERE order_id=#{id} ORDER BY id") List<Map<String,Object>> items(Long id);
 @Select("SELECT * FROM crm_order_price_log WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> logs(Long id);
 @Insert("INSERT INTO crm_sales_order(order_no,customer_id,customer_name,owner_id,original_amount,discount_amount,payable_amount,request_json,discounts) VALUES(#{orderNo},#{customerId},#{customerName},#{ownerId},#{originalAmount},#{discountAmount},#{payableAmount},#{requestJson},#{discounts})")
 @Options(useGeneratedKeys=true,keyProperty="id") void insertOrder(Map<String,Object> order);
 @Update("UPDATE crm_sales_order SET original_amount=#{originalAmount},discount_amount=#{discountAmount},payable_amount=#{payableAmount},request_json=#{requestJson},discounts=#{discounts} WHERE id=#{id}") void updateOrder(Map<String,Object> order);
 @Insert("INSERT INTO crm_order_item(order_id,product_id,product_name,unit,quantity,original_price,deal_price,original_amount,payable_amount,discount_amount,bundle_name) VALUES(#{orderId},#{i.productId},#{i.productName},#{i.unit},#{i.quantity},#{i.originalPrice},#{i.dealPrice},#{i.originalAmount},#{i.payableAmount},#{i.discountAmount},#{i.bundleName})")
 void insertItem(Long orderId,@Param("i") Item i);
 @Delete("DELETE FROM crm_order_item WHERE order_id=#{id}") void deleteItems(Long id);
 @Insert("INSERT INTO crm_order_price_log(order_id,before_amount,after_amount,reason,operator_id,operator_name,snapshot) VALUES(#{orderId},#{before},#{after},#{reason},#{operatorId},(SELECT name FROM sys_employee WHERE id=#{operatorId}),#{snapshot})")
 void log(Long orderId,BigDecimal before,BigDecimal after,String reason,Long operatorId,String snapshot);
 @Update("UPDATE crm_sales_order SET status=#{status},confirmed_at=CASE WHEN #{status}='已确认' AND confirmed_at IS NULL THEN NOW() ELSE confirmed_at END WHERE id=#{id}") void status(Long id,String status);
}
