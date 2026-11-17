package com.crm.customer;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @Transactional
class CustomerWorkspaceIntegrationTest {
 @Autowired CustomerWorkspaceService service;@Autowired CustomerService customers;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;@Autowired JwtUtil jwt;
 Long owner,other,admin,customer,product;
 Long employee(String role){String key=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status,employment_status) VALUES(?,?,?,'unused',1,1)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 @BeforeEach void setup(){owner=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");admin=employee("ROLE_ADMIN");login(owner);String name=UUID.randomUUID().toString();db.update("INSERT INTO crm_customer(name,owner_id,owner_name,in_pool) VALUES(?,?,'销售',0)",name,owner);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,name);db.update("INSERT INTO crm_product(name,price,status,stock) VALUES(?,10,'在售',100)",name);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,name);}
 @AfterEach void clear(){LoginContext.clear();}
 Long order(String status,LocalDate date,String amount){String no=UUID.randomUUID().toString();db.update("INSERT INTO crm_sales_order(order_no,customer_id,customer_name,owner_id,status,original_amount,discount_amount,payable_amount,request_json,discounts,confirmed_at) VALUES(?,?,'客户',?,?,?,0,?,'{}','[]',?)",no,customer,owner,status,amount,amount,date.atTime(10,15));Long id=db.queryForObject("SELECT id FROM crm_sales_order WHERE order_no=?",Long.class,no);db.update("INSERT INTO crm_order_item(order_id,product_id,product_name,unit,quantity,original_price,deal_price,original_amount,payable_amount,discount_amount) VALUES(?,?,'产品','套',10,10,10,100,100,0)",id,product);return id;}
 CustomerWorkspaceService.PlanRequest plan(){return new CustomerWorkspaceService.PlanRequest(product,30,LocalDate.now().minusDays(60),true,"每月联系确认采购数量");}
 @Test void customerSummaryCountsOnlyConfirmedOrdersAndListsLinkedRecords(){order("已确认",LocalDate.now().minusDays(5),"100");order("草稿",LocalDate.now(),"200");order("已取消",LocalDate.now(),"300");var result=service.detail(customer);var summary=(Map<?,?>)result.get("summary");assertEquals(new BigDecimal("100.00"),summary.get("confirmedAmount"));assertEquals(1,summary.get("confirmedOrders"));assertEquals(3,((List<?>)result.get("orders")).size());assertEquals(1,((List<?>)result.get("purchased")).size());var c=customers.list(null,null).stream().filter(x->x.getId().equals(customer)).findFirst().orElseThrow();assertEquals(new BigDecimal("100.00"),c.getPurchaseAmount());assertEquals(1,c.getPurchaseCount());}
 @Test void dueDateUsesLatestConfirmedPurchaseAndRecalculatesAfterCancellation(){order("已确认",LocalDate.now().minusDays(40),"100");Long latest=order("已确认",LocalDate.now().minusDays(2),"100");service.savePlan(customer,null,plan());var row=((List<Map<String,Object>>)service.detail(customer).get("plans")).get(0);assertEquals(LocalDate.now().plusDays(28).toString(),row.get("due_date").toString());db.update("UPDATE crm_sales_order SET status='已取消' WHERE id=?",latest);row=((List<Map<String,Object>>)service.detail(customer).get("plans")).get(0);assertEquals(LocalDate.now().minusDays(10).toString(),row.get("due_date").toString());}
 @Test void followSavesAuthenticatedAuthorAndNextContactWithoutInventingPurchase(){service.follow(customer,new CustomerWorkspaceService.FollowRequest("电话沟通","已沟通下月补货需求",LocalDateTime.now().plusDays(2)));assertEquals(owner,db.queryForObject("SELECT owner_id FROM crm_follow WHERE customer_id=?",Long.class,customer));assertNotNull(db.queryForObject("SELECT last_follow_time FROM crm_customer WHERE id=?",String.class,customer));assertTrue(((List<?>)service.reminders().get("contacts")).size()>0);assertEquals(0,((Map<?,?>)service.detail(customer).get("summary")).get("confirmedOrders"));}
 @Test void plansValidateOwnershipAndSnoozeCreatesAnAuditableAction(){Long id=service.savePlan(customer,null,plan());assertThrows(BusinessException.class,()->service.savePlan(customer,null,plan()));login(other);assertThrows(BusinessException.class,()->service.follow(customer,new CustomerWorkspaceService.FollowRequest("电话沟通","越权",null)));assertThrows(BusinessException.class,()->service.deletePlan(customer,id));assertTrue(((List<Map<String,Object>>)service.reminders().get("reminders")).stream().noneMatch(p->((Number)p.get("id")).longValue()==id));login(admin);service.snooze(customer,id,LocalDate.now().plusDays(7),"客户仓库仍有余量");assertTrue(db.queryForObject("SELECT content FROM crm_follow WHERE customer_id=?",String.class,customer).contains("客户仓库仍有余量"));service.deletePlan(customer,id);assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_repurchase_plan WHERE customer_id=?",Integer.class,customer));}
 @Test void workspaceAndPlanEndpointsSupportPagePayloadAndRejectAnonymousRequests()throws Exception{String token="Bearer "+jwt.generate(owner,"employee","销售");mvc.perform(get("/api/customers/"+customer+"/workspace").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.summary.confirmedOrders").value(0));mvc.perform(post("/api/customers/"+customer+"/repurchase-plans").header("Authorization",token).contentType("application/json").content("{\"productId\":"+product+",\"cycleDays\":30,\"firstDueDate\":\""+LocalDate.now()+"\",\"enabled\":true,\"remark\":\"定期确认补货\"}")).andExpect(jsonPath("$.code").value(200));mvc.perform(get("/api/customers/repurchase-reminders").header("Authorization",token)).andExpect(jsonPath("$.data.reminders").isArray());mvc.perform(get("/api/customers/"+customer+"/workspace")).andExpect(status().isUnauthorized());}
 @Test void postponingProcurementDoesNotCancelNextContactOrPretendAConversation(){
  service.follow(customer,new CustomerWorkspaceService.FollowRequest("微信沟通","约定下周确认采购数量",LocalDateTime.now().plusDays(4)));
  String last=db.queryForObject("SELECT last_follow_time FROM crm_customer WHERE id=?",String.class,customer);
  Long id=service.savePlan(customer,null,plan());service.snooze(customer,id,LocalDate.now().plusDays(10),"库存尚有余量");
  assertEquals(last,db.queryForObject("SELECT last_follow_time FROM crm_customer WHERE id=?",String.class,customer));
  assertTrue(((List<Map<String,Object>>)service.reminders().get("contacts")).stream().anyMatch(c->((Number)c.get("customer_id")).longValue()==customer));
 }
}
