package com.crm.inventory;

import org.apache.ibatis.annotations.*;
import java.util.*;

@Mapper
public interface InventoryMapper {
 @Select("SELECT *,stock-reserved_stock available_stock FROM crm_product ORDER BY id DESC") List<Map<String,Object>> products();
 @Select("SELECT * FROM crm_product WHERE id=#{id} FOR UPDATE") Map<String,Object> lockProduct(Long id);
 @Update("UPDATE crm_product SET stock=#{stock},reserved_stock=#{reserved} WHERE id=#{id}") void stock(Long id,Integer stock,int reserved);
 @Update("UPDATE crm_product SET safety_stock=#{value} WHERE id=#{id}") void safety(Long id,int value);
 @Insert("INSERT INTO crm_inventory_log(product_id,product_name,action,stock_before,stock_after,reserved_before,reserved_after,order_id,shipment_id,reason,operator_id,operator_name) VALUES(#{productId},#{productName},#{action},#{before},#{after},#{reservedBefore},#{reservedAfter},#{orderId},#{shipmentId},#{reason},#{operatorId},(SELECT name FROM sys_employee WHERE id=#{operatorId}))") void log(Map<String,Object> log);
 @Select("SELECT * FROM crm_inventory_log WHERE product_id=#{id} ORDER BY id DESC") List<Map<String,Object>> logs(Long id);
 @Select("SELECT COUNT(*) FROM crm_inventory_log WHERE product_id=#{id} AND action<>'期初登记'") int movements(Long id);
 @Insert("INSERT INTO crm_order_reservation(order_id,product_id,quantity) VALUES(#{orderId},#{productId},#{quantity})") void reserve(Long orderId,Long productId,int quantity);
 @Select("SELECT r.*,p.name product_name,p.unit FROM crm_order_reservation r JOIN crm_product p ON p.id=r.product_id WHERE r.order_id=#{id} ORDER BY r.product_id") List<Map<String,Object>> reservations(Long id);
 @Delete("DELETE FROM crm_order_reservation WHERE order_id=#{id}") void release(Long id);
 @Update("UPDATE crm_order_reservation SET shipped_quantity=shipped_quantity+#{quantity} WHERE order_id=#{orderId} AND product_id=#{productId}") void shipped(Long orderId,Long productId,int quantity);
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Update("UPDATE crm_sales_order SET fulfillment_status=#{status} WHERE id=#{id}") void fulfillment(Long id,String status);
 @Select("SELECT * FROM crm_shipment WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> shipments(Long id);
 @Select("SELECT * FROM crm_shipment WHERE request_key=#{key}") Map<String,Object> shipmentByKey(String key);
 @Insert("INSERT INTO crm_shipment(shipment_no,request_key,order_id,carrier,tracking_no,operator_id,operator_name,remark) VALUES(#{shipmentNo},#{requestKey},#{orderId},#{carrier},#{trackingNo},#{operatorId},(SELECT name FROM sys_employee WHERE id=#{operatorId}),#{remark})")
 @Options(useGeneratedKeys=true,keyProperty="id") void shipment(Map<String,Object> row);
 @Insert("INSERT INTO crm_shipment_item(shipment_id,product_id,product_name,unit,quantity) VALUES(#{shipmentId},#{productId},#{name},#{unit},#{quantity})") void shipmentItem(Long shipmentId,Long productId,String name,String unit,int quantity);
 @Select("SELECT * FROM crm_shipment_item WHERE shipment_id=#{id} ORDER BY product_id") List<Map<String,Object>> shipmentItems(Long id);
 @Update("UPDATE crm_shipment SET status='已签收',received_at=NOW(),received_by=(SELECT name FROM sys_employee WHERE id=#{employeeId}) WHERE id=#{id} AND order_id=#{orderId} AND status='已发货'") int receive(Long id,Long orderId,Long employeeId);
}
