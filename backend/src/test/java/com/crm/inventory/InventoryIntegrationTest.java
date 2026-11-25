package com.crm.inventory;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.order.*;
import com.crm.pricing.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class InventoryIntegrationTest {
 @Autowired InventoryAdjustmentService adjustments; @Autowired InventoryService inventory; @Autowired PricingService pricing; @Autowired OrderService catalog;
 @Autowired JdbcTemplate db; @Autowired MockMvc mvc; @Autowired JwtUtil jwt;
 Long admin,sales,product,customer,order;
 Long employee(String role){String key=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,status,employment_status) VALUES(?,?,'unused',?,1,1)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var user=new LoginUser();user.setEmployeeId(id);LoginContext.set(user);}
 @BeforeEach void setup(){admin=employee("ROLE_ADMIN");sales=employee("ROLE_SALESPERSON");login(admin);String name=UUID.randomUUID().toString();db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",name,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,name);db.update("INSERT INTO crm_product(name,price,stock,status) VALUES(?,10,100,'在售')",name);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,name);var request=new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,10)),List.of(),List.of(),null,null);order=((Number)pricing.save(null,request).get("id")).longValue();}
 @AfterEach void clear(){LoginContext.clear();}
 int value(String column){return db.queryForObject("SELECT "+column+" FROM crm_product WHERE id=?",Integer.class,product);}
 InventoryService.Shipment shipment(int qty){return new InventoryService.Shipment(UUID.randomUUID().toString(),"顺丰速运","SF"+UUID.randomUUID(),"",List.of(new InventoryService.Line(product,qty)));}
 String state(){return db.queryForObject("SELECT fulfillment_status FROM crm_sales_order WHERE id=?",String.class,order);}
 Long firstShipment(){return db.queryForObject("SELECT MIN(id) FROM crm_shipment WHERE order_id=?",Long.class,order);}
 @Test void partialShippingAndReceiptNeverDeductTwice(){
  pricing.confirm(order);assertEquals(100,value("stock"));assertEquals(10,value("reserved_stock"));assertEquals("待发货",state());
  var first=shipment(4);inventory.ship(order,first);assertEquals(96,value("stock"));assertEquals(6,value("reserved_stock"));assertEquals("部分发货",state());
  assertThrows(BusinessException.class,()->inventory.ship(order,first));assertEquals(96,value("stock"));
  assertThrows(BusinessException.class,()->pricing.cancel(order));
  inventory.receive(order,firstShipment());assertEquals("部分发货",state());
  inventory.ship(order,shipment(6));assertEquals("已发货",state());assertEquals(90,value("stock"));assertEquals(0,value("reserved_stock"));
  Long last=db.queryForObject("SELECT MAX(id) FROM crm_shipment WHERE order_id=?",Long.class,order);inventory.receive(order,last);assertEquals("已签收",state());assertThrows(BusinessException.class,()->inventory.receive(order,last));assertEquals(90,value("stock"));
  assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM crm_inventory_log WHERE order_id=?",Integer.class,order));
 }
 @Test void cancellationReleasesOnlyReservation(){pricing.confirm(order);pricing.cancel(order);assertEquals(100,value("stock"));assertEquals(0,value("reserved_stock"));assertEquals("已取消",state());assertThrows(BusinessException.class,()->pricing.cancel(order));}
 @Test void shipmentRejectsDraftExcessAndForeignProduct(){assertThrows(BusinessException.class,()->inventory.ship(order,shipment(1)));pricing.confirm(order);assertThrows(BusinessException.class,()->inventory.ship(order,shipment(11)));var r=new InventoryService.Shipment(UUID.randomUUID().toString(),"顺丰","123","",List.of(new InventoryService.Line(-1L,1)));assertThrows(BusinessException.class,()->inventory.ship(order,r));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_shipment WHERE order_id=?",Integer.class,order));assertEquals(100,value("stock"));}
 @Test void warehouseCountsCannotConsumeCommittedStockAndAllChangesAreLogged(){pricing.confirm(order);assertThrows(BusinessException.class,()->inventory.change(product,new InventoryService.Change("盘点",9,"盘点",null)));inventory.change(product,new InventoryService.Change("入库",20,"供应商到货",null));var application=adjustments.submit(new InventoryAdjustmentService.Request(product,"盘点",30,"仓库实盘",UUID.randomUUID().toString()));Long reviewer=((Number)application.get("approver_id")).longValue();login(reviewer);adjustments.review(((Number)application.get("id")).longValue(),new InventoryAdjustmentService.Decision(true,"实盘核实"));login(admin);inventory.change(product,new InventoryService.Change("预警设置",null,"调整补货线",25));assertEquals(30,value("stock"));assertEquals(10,value("reserved_stock"));assertEquals(25,value("safety_stock"));assertTrue(inventory.products().stream().anyMatch(p->((Number)p.get("id")).longValue()==product && ((Number)p.get("available_stock")).intValue()==20));assertEquals(4,inventory.logs(product).size());assertEquals("调整补货线（预警线：50 → 25）",inventory.logs(product).get(0).get("reason"));}
 @Test void salesCannotShipOrAlterStockAndAdjustmentKeepsShippingHistory(){pricing.confirm(order);login(sales);assertFalse(inventory.canShip());assertThrows(BusinessException.class,()->inventory.ship(order,shipment(2)));assertThrows(BusinessException.class,()->inventory.change(product,new InventoryService.Change("入库",1,"补货",null)));login(admin);inventory.ship(order,shipment(2));pricing.adjust(order,new BigDecimal("80.00"),"长期客户优惠");assertEquals(1,((List<?>)pricing.detail(order).get("shipments")).size());inventory.ship(order,shipment(8));assertEquals(90,value("stock"));assertEquals("已发货",state());}
 @Test void productArchiveCannotBypassReservations(){pricing.confirm(order);var request=new ProductRequest("产品","其他",UUID.randomUUID().toString(),BigDecimal.TEN,"件","在售",5);assertThrows(BusinessException.class,()->catalog.updateProduct(product,request));assertEquals(100,value("stock"));}
 @Test void browserEndpointsEnforceRoleAndPersistShipment() throws Exception {
  pricing.confirm(order);String token="Bearer "+jwt.generate(admin,"warehouse-admin","管理员");
  mvc.perform(post("/api/sales-orders/"+order+"/shipments").header("Authorization",token).contentType("application/json").content(pricing.encode(shipment(3)))).andExpect(jsonPath("$.code").value(200));
  mvc.perform(get("/api/sales-orders/"+order).header("Authorization",token)).andExpect(jsonPath("$.data.fulfillment_status").value("部分发货")).andExpect(jsonPath("$.data.shipments[0].items[0].quantity").value(3));
  String salesToken="Bearer "+jwt.generate(sales,"sales","销售");
  mvc.perform(post("/api/inventory/"+product+"/change").header("Authorization",salesToken).contentType("application/json").content("{\"action\":\"入库\",\"quantity\":5,\"reason\":\"补货\"}")).andExpect(jsonPath("$.code").value(403));
  assertEquals(97,value("stock"));
 }
 @Autowired CustomerPriceMapper customerPrices;
 @Test void customerPriceCapturesConfirmationAndRepricingWithoutOverwritingHistory() throws Exception {
  assertTrue(customerPrices.history(customer).isEmpty());pricing.confirm(order);assertEquals(1,customerPrices.history(customer).size());customerPrices.capture(order);assertEquals(1,customerPrices.history(customer).size());
  pricing.adjust(order,new BigDecimal("80.00"),"客户复购优惠");var history=customerPrices.history(customer);assertEquals(2,history.size());assertEquals(new BigDecimal("80.00"),history.get(0).get("payable_amount"));assertEquals(new BigDecimal("100.00"),history.get(1).get("payable_amount"));
  db.update("UPDATE crm_product SET price=99 WHERE id=?",product);assertEquals(new BigDecimal("80.00"),customerPrices.history(customer).get(0).get("payable_amount"));
  mvc.perform(get("/api/sales-orders/customer-prices").param("customerId",customer.toString()).header("Authorization","Bearer "+jwt.generate(admin,"admin","管理员"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2));
  Long outsider=employee("ROLE_SALESPERSON");mvc.perform(get("/api/sales-orders/customer-prices").param("customerId",customer.toString()).header("Authorization","Bearer "+jwt.generate(outsider,"other","其他销售"))).andExpect(status().isBadRequest());login(admin);pricing.cancel(order);assertEquals("已取消",customerPrices.history(customer).get(0).get("status"));
 }
}
