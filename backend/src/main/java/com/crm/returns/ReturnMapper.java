package com.crm.returns;

import org.apache.ibatis.annotations.*;
import java.util.*;
import java.math.BigDecimal;

@Mapper
public interface ReturnMapper {
 @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE") Map<String,Object> lockOrder(Long id);
 @Select("SELECT * FROM crm_order_return WHERE order_id=#{id} ORDER BY id DESC") List<Map<String,Object>> list(Long id);
 @Select("SELECT * FROM crm_order_return WHERE id=#{id} AND order_id=#{orderId} FOR UPDATE") Map<String,Object> lock(Long orderId,Long id);
 @Select("SELECT COUNT(*) FROM crm_order_return WHERE order_id=#{id} AND status<>'已驳回'") int priceLocks(Long id);
 @Select("SELECT COUNT(*) FROM crm_order_return WHERE order_id=#{id} AND status IN('待审核','待收货','差异待审批','待退款')") int pending(Long id);
 @Select("SELECT COUNT(*) FROM crm_order_return WHERE request_key=#{key}") int requestExists(String key);
 @Select("SELECT * FROM crm_order_return_item WHERE return_id=#{id} ORDER BY product_id") List<Map<String,Object>> items(Long id);
 @Select("SELECT * FROM crm_order_return_event WHERE return_id=#{id} ORDER BY id") List<Map<String,Object>> events(Long id);
 @Select("SELECT * FROM crm_order_refund WHERE return_id=#{id}") Map<String,Object> refund(Long id);
 @Select("""
 SELECT i.product_id,MAX(i.product_name) product_name,MAX(i.unit) unit,SUM(i.quantity) ordered_quantity,SUM(i.payable_amount) deal_amount,
 COALESCE((SELECT r.shipped_quantity FROM crm_order_reservation r WHERE r.order_id=#{id} AND r.product_id=i.product_id),0) shipped_quantity,
 COALESCE((SELECT SUM(COALESCE(ri.settled_quantity,ri.quantity)) FROM crm_order_return_item ri JOIN crm_order_return ret ON ret.id=ri.return_id WHERE ret.order_id=#{id} AND ret.status<>'已驳回' AND ri.product_id=i.product_id),0) claimed_quantity,
 COALESCE((SELECT SUM(ri.refund_amount) FROM crm_order_return_item ri JOIN crm_order_return ret ON ret.id=ri.return_id WHERE ret.order_id=#{id} AND ret.status<>'已驳回' AND ri.product_id=i.product_id),0) claimed_amount
 FROM crm_order_item i WHERE i.order_id=#{id} GROUP BY i.product_id ORDER BY i.product_id
 """) List<Map<String,Object>> options(Long id);
 @Insert("INSERT INTO crm_order_return(return_no,request_key,order_id,reason,refund_amount,applicant_id,applicant_name) VALUES(#{returnNo},#{requestKey},#{orderId},#{reason},#{amount},#{employeeId},(SELECT name FROM sys_employee WHERE id=#{employeeId}))")
 @Options(useGeneratedKeys=true,keyProperty="id") void insert(Map<String,Object> row);
 @Insert("INSERT INTO crm_order_return_item(return_id,product_id,product_name,unit,quantity,ordered_quantity,original_deal_amount,refund_amount) VALUES(#{returnId},#{productId},#{productName},#{unit},#{quantity},#{orderedQuantity},#{dealAmount},#{amount})") void item(Map<String,Object> row);
 @Update("UPDATE crm_order_return SET status=#{status} WHERE id=#{id}") void status(Long id,String status);
 @Update("UPDATE crm_order_return_item SET received_quantity=#{received},good_quantity=#{good},bad_quantity=#{received}-#{good} WHERE return_id=#{returnId} AND product_id=#{productId}") void inspect(Long returnId,Long productId,int received,int good);
 @Insert("INSERT INTO crm_order_return_event(return_id,action,reason,operator_id,operator_name) VALUES(#{id},#{action},#{reason},#{employeeId},(SELECT name FROM sys_employee WHERE id=#{employeeId}))") void event(Long id,String action,String reason,Long employeeId);
 @Insert("INSERT INTO crm_order_refund(return_id,order_id,amount,credit_amount,method,reference_no,reason,operator_id,operator_name) VALUES(#{returnId},#{orderId},#{amount},#{credit},#{method},#{referenceNo},#{reason},#{employeeId},(SELECT name FROM sys_employee WHERE id=#{employeeId}))") void refundRecord(Long returnId,Long orderId,BigDecimal amount,BigDecimal credit,String method,String referenceNo,String reason,Long employeeId);
 @Update("UPDATE crm_sales_order SET refunded_amount=refunded_amount+#{amount} WHERE id=#{id}") void refundTotal(Long id,BigDecimal amount);
 @Select("SELECT COUNT(*) FROM crm_order_refund WHERE reference_no=#{reference}") int refundReference(String reference);

 @Update("UPDATE crm_order_return SET inspection_revision=inspection_revision+1 WHERE id=#{id}") void inspectionVersion(Long id);
 @Update("UPDATE crm_order_return SET status='差异待审批',difference_reason=#{reason},difference_amount=#{amount},difference_snapshot=#{snapshot} WHERE id=#{id}") void requestDifference(Long id,String reason,BigDecimal amount,String snapshot);
 @Update("UPDATE crm_order_return_item SET original_refund_amount=COALESCE(original_refund_amount,refund_amount),refund_amount=#{amount},settled_quantity=received_quantity WHERE return_id=#{returnId} AND product_id=#{productId}") void settleDifferenceLine(Long returnId,Long productId,BigDecimal amount);
 @Update("UPDATE crm_order_return SET original_refund_amount=COALESCE(original_refund_amount,refund_amount),refund_amount=#{amount},difference_closed=1,status=#{status} WHERE id=#{id}") void closeDifference(Long id,BigDecimal amount,String status);
}
