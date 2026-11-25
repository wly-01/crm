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
class InventoryAdjustmentIntegrationTest {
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

 Long apply(String action,int quantity){return ((Number)adjustments.submit(new InventoryAdjustmentService.Request(product,action,quantity,"核对实际仓库差异",UUID.randomUUID().toString())).get("id")).longValue();}
 // Validate the assigned role without assuming the fixture is the first active director.
 Long assignedDirector(Long aid){Long person=db.queryForObject("SELECT approver_id FROM crm_inventory_adjustment WHERE id=?",Long.class,aid);assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=? AND r.code='ROLE_SALES_DIRECTOR'",Integer.class,person));return person;}
 String status(Long aid){return db.queryForObject("SELECT status FROM crm_inventory_adjustment WHERE id=?",String.class,aid);}
 void approve(Long aid){var row=adjustments.detail(aid);login(((Number)row.get("approver_id")).longValue());adjustments.review(aid,new InventoryAdjustmentService.Decision(true,"核实差异及原因后批准"));}
 @Test void countOnlyChangesStockAfterIndependentReview(){pricing.confirm(order);Long aid=apply("盘点",80);assertEquals(100,value("stock"));assertThrows(BusinessException.class,()->adjustments.review(aid,new InventoryAdjustmentService.Decision(true,"不能自审")));approve(aid);assertEquals("已执行",status(aid));assertEquals(80,value("stock"));assertEquals(10,value("reserved_stock"));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM crm_inventory_log WHERE adjustment_id=?",Integer.class,aid));assertThrows(BusinessException.class,()->adjustments.review(aid,new InventoryAdjustmentService.Decision(true,"重复请求")));assertEquals(80,value("stock"));}
 @Test void damageAndPositiveAndNegativeChangesKeepEvidence(){Long aid=apply("报损",5);approve(aid);assertEquals(95,value("stock"));login(admin);Long gain=apply("调整",3);approve(gain);assertEquals(98,value("stock"));login(admin);Long loss=apply("调整",-2);approve(loss);assertEquals(96,value("stock"));assertEquals(2,adjustments.detail(loss).get("events") instanceof List<?> events?events.size():0);}
 @Test void stockMovementInvalidatesOldCountEvenIfQuantityReturnsToSameValue(){Long aid=apply("盘点",80);inventory.change(product,new InventoryService.Change("入库",5,"实际到货",null));db.update("UPDATE crm_product SET stock=100 WHERE id=?",product);approve(aid);assertEquals("已失效",status(aid));assertEquals(100,value("stock"));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_inventory_log WHERE adjustment_id=?",Integer.class,aid));}
 @Test void reservationChangeAlsoInvalidatesApplication(){Long aid=apply("盘点",80);pricing.confirm(order);approve(aid);assertEquals("已失效",status(aid));assertEquals(100,value("stock"));assertEquals(10,value("reserved_stock"));}
 @Test void cannotSubmitBelowReservationsOrDuplicatePending(){pricing.confirm(order);assertThrows(BusinessException.class,()->apply("盘点",9));assertThrows(BusinessException.class,()->apply("报损",91));Long aid=apply("盘点",80);assertThrows(BusinessException.class,()->apply("报损",1));adjustments.withdraw(aid,"重新核对");assertEquals("已撤回",status(aid));assertEquals(100,value("stock"));assertNotNull(apply("盘点",81));}
 @Test void rejectDoesNotUpdateStockAndOtherApplicantsCannotWithdraw(){Long aid=apply("盘点",80);Long warehouse=employee("ROLE_PRODUCT_ADMIN");login(warehouse);assertThrows(BusinessException.class,()->adjustments.withdraw(aid,"他人申请"));login(admin);var row=adjustments.detail(aid);login(((Number)row.get("approver_id")).longValue());adjustments.review(aid,new InventoryAdjustmentService.Decision(false,"请补充盘点依据"));assertEquals("已驳回",status(aid));assertEquals(100,value("stock"));}
 @Test void directorCanReviewButSalesAndManagersCannotSubmitOrReview(){Long director=employee("ROLE_SALES_DIRECTOR"),warehouse=employee("ROLE_PRODUCT_ADMIN"),manager=employee("ROLE_SALES_MANAGER");login(warehouse);Long aid=apply("报损",2);director=assignedDirector(aid);for(Long actor:List.of(sales,manager)){login(actor);assertThrows(BusinessException.class,()->apply("盘点",90));assertThrows(BusinessException.class,()->adjustments.detail(aid));assertThrows(BusinessException.class,()->adjustments.review(aid,new InventoryAdjustmentService.Decision(true,"越权审核")));}login(director);assertEquals(true,adjustments.detail(aid).get("canReview"));adjustments.review(aid,new InventoryAdjustmentService.Decision(true,"核对报损"));assertEquals(98,value("stock"));}
 @Test void pendingApplicationProtectsProductAndArchiveCannotBypassApproval(){Long aid=apply("盘点",80);assertThrows(BusinessException.class,()->inventory.checkDelete(product));assertThrows(BusinessException.class,()->inventory.setFromProduct(product,80));assertThrows(BusinessException.class,()->inventory.change(product,new InventoryService.Change("盘点",80,"绕过申请",null)));assertEquals("待审批",status(aid));assertEquals(100,value("stock"));}
 @Test void firstCountMayRegisterUnknownStockButRequiresApproval(){db.update("UPDATE crm_product SET stock=NULL WHERE id=?",product);Long aid=apply("盘点",25);assertNull(db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,product));approve(aid);assertEquals(25,value("stock"));}
 @Test void httpEndpointsAndTodoUseCurrentReviewer()throws Exception{Long director=employee("ROLE_SALES_DIRECTOR"),warehouse=employee("ROLE_PRODUCT_ADMIN");String token="Bearer "+jwt.generate(warehouse,"warehouse","商品管理员");mvc.perform(post("/api/inventory-adjustments").header("Authorization",token).contentType("application/json").content("{\"productId\":"+product+",\"action\":\"报损\",\"quantity\":2,\"reason\":\"实际破损\",\"requestKey\":\""+UUID.randomUUID()+"\"}")).andExpect(jsonPath("$.code").value(200));Long aid=db.queryForObject("SELECT MAX(id) FROM crm_inventory_adjustment WHERE product_id=?",Long.class,product);director=assignedDirector(aid);String directorToken="Bearer "+jwt.generate(director,"director","销售总监");mvc.perform(get("/api/todos").header("Authorization",directorToken)).andExpect(jsonPath("$.data.items[?(@.key == 'inventory-adjustment:"+aid+"')]").isNotEmpty());mvc.perform(post("/api/inventory-adjustments/"+aid+"/review").header("Authorization",directorToken).contentType("application/json").content("{\"pass\":true,\"reason\":\"核实通过\"}")).andExpect(jsonPath("$.data.status").value("已执行"));assertEquals(98,value("stock"));}
}
