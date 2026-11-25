package com.crm.inventory;

import com.crm.auth.BusinessAccess;
import com.crm.auth.LoginContext;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor
public class InventoryService {
 private final InventoryMapper db;
 private final com.crm.credit.CreditService credit;
 private final InventoryAdjustmentMapper adjustments;
 private final com.crm.auth.DataScope scope;
 private final BusinessAccess access;
 public record Line(Long productId,Integer quantity) {}
 public record Shipment(String requestKey,String carrier,String trackingNo,String remark,List<Line> items) {}
 public record Change(String action,Integer quantity,String reason,Integer safetyStock) {}
 public boolean canShip(){return access.admin() || access.warehouse() || access.roleCodes().contains("ROLE_ORDER_SPECIALIST") || access.roleCodes().contains("ROLE_PRODUCT_ADMIN");}
 public boolean canStock(){return access.admin() || access.roleCodes().contains("ROLE_PRODUCT_ADMIN");}
 private void require(boolean allowed){if(!allowed)throw new BusinessException("没有该操作的权限");}
 private static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 private static int n(Object value){return ((Number)value).intValue();}
 private static long id(Object value){return ((Number)value).longValue();}
 private static Integer stock(Map<String,Object> p){return p.get("stock")==null?null:n(p.get("stock"));}
 private Long operator(){return LoginContext.get()==null?null:LoginContext.get().getEmployeeId();}
 private Map<String,Object> product(Long id){var p=db.lockProduct(id);check(p!=null,"产品不存在");return p;}
 private void reason(String reason){check(reason!=null && !reason.isBlank() && reason.length()<=500,"请填写500字以内的操作原因");}
 public List<Map<String,Object>> products(){return db.products();}
 public List<Map<String,Object>> logs(Long id){return db.logs(id);}
 private void log(Map<String,Object> p,String action,Integer after,int reserved,Long orderId,Long shipmentId,String reason){
  var r=new HashMap<String,Object>();r.put("productId",p.get("id"));r.put("productName",p.get("name"));r.put("action",action);r.put("before",p.get("stock"));r.put("after",after);r.put("reservedBefore",p.get("reserved_stock"));r.put("reservedAfter",reserved);r.put("orderId",orderId);r.put("shipmentId",shipmentId);r.put("reason",reason);r.put("operatorId",operator());db.log(r);
 }
 // 产品档案的原有库存编辑也写入流水，并遵守已占用库存约束。
 public void opening(Long id){var p=product(id);Integer initial=stock(p);p.put("stock",null);log(p,"期初登记",initial,n(p.get("reserved_stock")),null,null,"新增产品库存登记");}
 public void setFromProduct(Long id,Integer stock){if(stock==null)return;var p=product(id);check(Objects.equals(stock(p),stock),"请在库存管理提交盘点或调整申请，审批后更新库存");}
 public void checkDelete(Long id){check(db.movements(id)==0&&adjustments.pending(id)==0,"产品已有库存流水或待审批申请，请下架以保留历史记录");}
 @Transactional public void change(Long id,Change r){
  require(canStock());check(!"盘点".equals(r.action()),"盘点须提交库存调整申请，审批后生效");reason(r.reason());var p=product(id);int reserved=n(p.get("reserved_stock"));
  check(r.action()!=null && List.of("入库","盘点","预警设置").contains(r.action()),"库存操作类型不正确");
  if(r.action().equals("预警设置")){check(r.reason().length()<=450,"预警设置原因最多450字");check(r.safetyStock()!=null && r.safetyStock()>=0 && r.safetyStock()<=100000000,"预警线须为0至100000000");log(p,"预警设置",stock(p),reserved,null,null,r.reason()+"（预警线："+p.get("safety_stock")+" → "+r.safetyStock()+"）");db.safety(id,r.safetyStock());return;}
  check(r.quantity()!=null && r.quantity()>=0 && r.quantity()<=100000000,"数量须为0至100000000");
  long after=r.quantity();if(r.action().equals("入库")){check(r.quantity()>0,"入库数量须大于0");check(p.get("stock")!=null,"请先盘点录入实物库存");after+=stock(p);}
  check(after<=Integer.MAX_VALUE && after>=reserved,"盘点后库存不能低于已占用数量，且不能超过库存上限");
  log(p,r.action(),(int)after,reserved,null,null,r.reason());db.stock(id,(int)after,reserved);
 }
 // 调用方先锁订单，随后统一按产品编号锁库存，避免多商品订单互相死锁。
 public void reserve(Long orderId,SortedMap<Long,Integer> counts){
  for(var entry:counts.entrySet()){var p=product(entry.getKey());int qty=entry.getValue(),reserved=n(p.get("reserved_stock"));check("在售".equals(p.get("status")) && p.get("stock")!=null && stock(p)-reserved>=qty,"商品已下架或可用库存不足");log(p,"订单占用",stock(p),reserved+qty,orderId,null,"确认订单占用库存");db.stock(entry.getKey(),stock(p),reserved+qty);db.reserve(orderId,entry.getKey(),qty);}
  db.fulfillment(orderId,"待发货");
 }
 public void cancel(Long orderId){
  var rows=db.reservations(orderId);check(rows.stream().noneMatch(r->n(r.get("shipped_quantity"))>0),"订单已发货，不能直接取消；需通过退货流程处理");
  for(var r:rows){Long pid=id(r.get("product_id"));var p=product(pid);int next=n(p.get("reserved_stock"))-n(r.get("quantity"));check(next>=0,"库存占用不一致，请核对");log(p,"取消释放",stock(p),next,orderId,null,"取消订单释放占用");db.stock(pid,stock(p),next);}
  db.release(orderId);db.fulfillment(orderId,"已取消");
 }
 public Map<String,Object> fulfillment(Long orderId){var shipments=db.shipments(orderId);for(var s:shipments)s.put("items",db.shipmentItems(id(s.get("id"))));return Map.of("reservations",db.reservations(orderId),"shipments",shipments);}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void ship(Long orderId,Shipment r){
  require(canShip());var order=db.lockOrder(orderId);check(order!=null && scope.readOrder(scope.number(order.get("owner_id"))) && "已确认".equals(order.get("status")),"只有已确认订单可以发货");credit.requireShipping(order);
  check(r.requestKey()!=null && r.requestKey().matches("[a-zA-Z0-9-]{16,64}"),"发货请求标识无效，请重新打开发货窗口");
  var previous=db.shipmentByKey(r.requestKey());if(previous!=null){check(id(previous.get("order_id"))==orderId,"发货请求标识已使用");throw new BusinessException("该批次已经发货，请刷新查看物流记录");}
  check(r.carrier()!=null && !r.carrier().isBlank() && r.carrier().length()<=100 && r.trackingNo()!=null && !r.trackingNo().isBlank() && r.trackingNo().length()<=100,"请填写100字以内的物流公司与运单号");
  check(r.remark()==null || r.remark().length()<=500,"备注最多500字");check(r.items()!=null && !r.items().isEmpty(),"请选择本次发货商品");
  var counts=new TreeMap<Long,Integer>();for(var line:r.items()){check(line.productId()!=null && line.quantity()!=null && line.quantity()>0 && line.quantity()<=100000000,"发货数量须为正整数");check(counts.put(line.productId(),line.quantity())==null,"商品不能重复");}
  var reservations=db.reservations(orderId);var ship=new HashMap<String,Object>();ship.put("shipmentNo","SH"+UUID.randomUUID().toString().replace("-",""));ship.put("requestKey",r.requestKey());ship.put("orderId",orderId);ship.put("carrier",r.carrier().trim());ship.put("trackingNo",r.trackingNo().trim());ship.put("remark",r.remark()==null?"":r.remark().trim());ship.put("operatorId",operator());
  // 先校验整批，再写入物流及库存。
  for(var e:counts.entrySet()){var reservation=reservations.stream().filter(x->id(x.get("product_id"))==e.getKey()).findFirst().orElseThrow(()->new BusinessException("商品不属于该订单"));check(e.getValue()<=n(reservation.get("quantity"))-n(reservation.get("shipped_quantity")),"发货数量超过剩余待发数量");var p=product(e.getKey());check(p.get("stock")!=null && n(p.get("stock"))>=e.getValue() && n(p.get("reserved_stock"))>=e.getValue(),"库存不足或占用数据不一致");}
  db.shipment(ship);Long shipmentId=id(ship.get("id"));
  for(var e:counts.entrySet()){var p=product(e.getKey());int after=n(p.get("stock"))-e.getValue(),reserved=n(p.get("reserved_stock"))-e.getValue();log(p,"发货出库",after,reserved,orderId,shipmentId,"订单发货，运单："+r.trackingNo());db.stock(e.getKey(),after,reserved);db.shipped(orderId,e.getKey(),e.getValue());db.shipmentItem(shipmentId,e.getKey(),p.get("name").toString(),(String)p.get("unit"),e.getValue());}
  refresh(orderId);
 }
 private void refresh(Long orderId){boolean complete=db.reservations(orderId).stream().allMatch(r->n(r.get("quantity"))==n(r.get("shipped_quantity")));boolean received=db.shipments(orderId).stream().allMatch(s->"已签收".equals(s.get("status")));db.fulfillment(orderId,complete?(received?"已签收":"已发货"):"部分发货");if(complete&&received)credit.signed(orderId);}
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void receive(Long orderId,Long shipmentId){require(canShip());var order=db.lockOrder(orderId);check(order!=null && scope.readOrder(scope.number(order.get("owner_id"))) && "已确认".equals(order.get("status")),"订单不存在或已取消");credit.lockCustomer(order);check(db.receive(shipmentId,orderId,operator())==1,"该批次不存在或已经签收");refresh(orderId);}
}
