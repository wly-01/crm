package com.crm.todo;
import com.crm.auth.*;
import com.crm.pricing.*;
import com.crm.inventory.InventoryService;
import com.crm.returns.ReturnService;
import com.crm.account.AccountService;
import com.crm.customer.CustomerWorkspaceService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class TodoIntegrationTest {
 @Autowired com.crm.approval.ApprovalService approvals; @Autowired TodoService todos; @Autowired PricingService pricing; @Autowired InventoryService inventory; @Autowired ReturnService returns; @Autowired AccountService accounts; @Autowired CustomerWorkspaceService customers; @Autowired JdbcTemplate db; @Autowired MockMvc mvc; @Autowired JwtUtil jwt;
 Long admin,sales,other,manager,ops,warehouse,finance,customer,product,order;
 String key(){return UUID.randomUUID().toString();}
 Long employee(String role){String key=key();db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,department_id,status,employment_status) VALUES(?,?,'unused',?,24,1,1)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 @BeforeEach void setup(){admin=employee("ROLE_ADMIN");sales=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");manager=employee("ROLE_SALES_MANAGER");ops=employee("ROLE_OPERATOR");warehouse=employee("ROLE_PRODUCT_ADMIN");finance=employee("ROLE_FINANCE");db.update("UPDATE sys_department SET manager_id=? WHERE id=24",manager);String key=key();db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",key,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,key);db.update("INSERT INTO crm_product(name,price,stock,status) VALUES(?,10,100,'在售')",key);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,key);login(sales);order=((Number)pricing.save(null,new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,10)),List.of(),List.of(),null,null)).get("id")).longValue();pricing.confirm(order);}
 @AfterEach void clear(){LoginContext.clear();}
 List<TodoService.Task> tasks(){return (List<TodoService.Task>)todos.list().get("items");}
 boolean has(String key){return tasks().stream().anyMatch(t->t.key().equals(key));}
 TodoService.Task task(String key){return tasks().stream().filter(t->t.key().equals(key)).findFirst().orElseThrow();}
 void ship(int qty){inventory.ship(order,new InventoryService.Shipment(key(),"顺丰","SF"+key(),"",List.of(new InventoryService.Line(product,qty))));}
 Long apply(){var lines=List.of(new ReturnService.Line(product,2));var a=new ReturnService.Application(key(),"客户退货",lines,new BigDecimal("20.00"));returns.apply(order,a);return db.queryForObject("SELECT MAX(id) FROM crm_order_return WHERE order_id=?",Long.class,order);}
 @Test void shippingTaskBelongsToWarehouseAndVanishesOnlyAfterAllShipped(){assertFalse(has("ship:"+order));login(finance);assertFalse(has("ship:"+order));login(warehouse);assertTrue(has("ship:"+order));assertEquals("shipping",task("ship:"+order).query().get("tab"));ship(4);assertTrue(has("ship:"+order));ship(6);assertFalse(has("ship:"+order));}
 @Test void returnTasksMoveBetweenRolesAndDisappearAfterSettlement(){login(admin);ship(4);login(sales);Long rid=apply();assertFalse(has("return:"+rid));login(manager);assertEquals("退货审核",task("return:"+rid).type());assertEquals(rid.toString(),task("return:"+rid).query().get("returnId"));returns.review(order,rid,new ReturnService.Review(true,"同意"));assertFalse(has("return:"+rid));login(warehouse);assertEquals("退货验收",task("return:"+rid).type());returns.inspect(order,rid,new ReturnService.Inspection("全部退回合格",List.of(new ReturnService.InspectionLine(product,2,2)),inspectionVersion(rid)));assertFalse(has("return:"+rid));login(admin);Long authorization=db.queryForObject("SELECT id FROM crm_approval WHERE business_type='REFUND' AND reference_id=? AND status='审批中'",Long.class,rid);approvals.review(authorization,new com.crm.approval.ApprovalService.Decision(true,"核实结算授权"));login(finance);assertEquals("退货结算",task("return:"+rid).type());returns.refund(order,rid,new ReturnService.Refund("无需付款",key(),"冲减欠款",BigDecimal.ZERO));assertFalse(has("return:"+rid));}
 @Test void managerDoesNotGetTaskForOwnApplication(){login(admin);ship(2);login(manager);Long rid=apply();assertFalse(has("return:"+rid));login(admin);assertTrue(has("return:"+rid));returns.review(order,rid,new ReturnService.Review(false,"退回重新核实"));assertFalse(has("return:"+rid));}
 @Test void overdueReceivableUsesActualDueDateAndDisappearsWhenPaid(){login(finance);accounts.due(order,new AccountService.Due(LocalDate.now().minusDays(1),"约定期限"));var t=task("collect:"+order);assertTrue(t.overdue());assertEquals("account",t.query().get("tab"));login(sales);assertFalse(has("collect:"+order));login(finance);accounts.receive(order,new AccountService.Receipt(key(),new BigDecimal("100.00"),LocalDate.now(),"银行转账",key(),"已核实到账",null));assertFalse(has("collect:"+order));}
 @Test void contactRemindersAreOwnerScopedAndLatestFollowReplacesOldDate(){db.update("INSERT INTO crm_follow(customer_id,customer_name,method,content,owner_id,owner_name,next_contact_at) VALUES(?,'客户','电话沟通','约定联系',?,'销售',?)",customer,sales,LocalDateTime.now().minusDays(1));login(sales);assertTrue(task("contact:"+customer).overdue());login(other);assertFalse(has("contact:"+customer));login(finance);assertFalse(has("contact:"+customer));login(sales);customers.follow(customer,new CustomerWorkspaceService.FollowRequest("微信沟通","本次已完成沟通，暂无下次约定",null));assertFalse(has("contact:"+customer));assertTrue(((Number)todos.list().get("followedToday")).intValue()>=1);}
 @Test void leadAndPoolTasksRespectExistingDistributionRules(){String name=key();db.update("INSERT INTO crm_lead(name,company,status,owner_id,owner_name,in_pool,created_at) VALUES(?,'客户','新线索',?,'销售',0,?)",name,sales,LocalDateTime.now().minusDays(3));Long lead=db.queryForObject("SELECT id FROM crm_lead WHERE name=?",Long.class,name);login(sales);assertTrue(task("lead:"+lead).overdue());login(other);assertFalse(has("lead:"+lead));db.update("UPDATE crm_lead SET status='已联系' WHERE id=?",lead);login(sales);assertFalse(has("lead:"+lead));db.update("UPDATE crm_lead SET in_pool=1,owner_id=NULL,enter_pool_time=NOW() WHERE id=?",lead);login(ops);assertTrue(has("pool:"+lead));login(manager);assertFalse(has("pool:"+lead));}
 @Test void taskReadsDoNotCreateBusinessRecordsOrNewFacts(){login(admin);int before=db.queryForObject("SELECT COUNT(*) FROM crm_order_price_log WHERE order_id=?",Integer.class,order);var first=tasks();var second=tasks();assertEquals(first.size(),second.size());assertEquals(before,db.queryForObject("SELECT COUNT(*) FROM crm_order_price_log WHERE order_id=?",Integer.class,order));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_shipment WHERE order_id=?",Integer.class,order));}
 @Test void endpointHasRoleScopedTasksAndDeepLinks()throws Exception{String token="Bearer "+jwt.generate(warehouse,"warehouse","产品管理员");mvc.perform(get("/api/todos").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));login(warehouse);var t=task("ship:"+order);assertEquals("/order/sales",t.path());assertEquals(order.toString(),t.query().get("orderId"));}
 int inspectionVersion(Long rid){return db.queryForObject("SELECT inspection_revision FROM crm_order_return WHERE id=?",Integer.class,rid);}
}
