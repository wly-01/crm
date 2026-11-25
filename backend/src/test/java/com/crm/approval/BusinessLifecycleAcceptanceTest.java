package com.crm.approval;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.pricing.*;
import com.crm.inventory.InventoryService;
import com.crm.returns.ReturnService;
import com.crm.account.AccountService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class BusinessLifecycleAcceptanceTest {
 @Autowired ApprovalSettingsService settings;@Autowired ApprovalStageMapper stages;@Autowired ApprovalService approvals;@Autowired ApprovalWorkflow flow;@Autowired PricingService pricing;@Autowired ReturnService returns;@Autowired InventoryService inventory;@Autowired AccountService accounts;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;@Autowired JwtUtil jwt;
 Long admin,manager,sales,other,outsider,finance,department,customer,product,order;
 String key(){return UUID.randomUUID().toString();} BigDecimal bd(String s){return new BigDecimal(s);}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 Long employee(String role,Long dept){String k=key();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,department_id,status,employment_status) VALUES(?,?,?,'unused',?,1,1)",k,k,k,dept);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,k);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 @BeforeEach void setup(){String k=key();db.update("INSERT INTO sys_department(name,code) VALUES(?,?)",k,k);department=db.queryForObject("SELECT id FROM sys_department WHERE code=?",Long.class,k);admin=employee("ROLE_ADMIN",null);manager=employee("ROLE_SALES_MANAGER",department);sales=employee("ROLE_SALESPERSON",department);other=employee("ROLE_SALESPERSON",department);outsider=employee("ROLE_SALES_MANAGER",null);finance=employee("ROLE_FINANCE",department);db.update("UPDATE sys_department SET manager_id=? WHERE id=?",manager,department);db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",k,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,k);db.update("INSERT INTO crm_product(name,price,stock,status) VALUES(?,10,100,'在售')",k);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,k);login(sales);order=id(pricing.save(null,request(10,List.of())));}
 @AfterEach void clear(){LoginContext.clear();}
 Long id(Map<String,Object> m){return ((Number)m.get("id")).longValue();}
 PricingModels.OrderRequest request(int quantity,List<Long> promotions){return new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,quantity)),List.of(),promotions,null,null);}
 Long discount(){login(admin);var p=new PricingModels.Promotion();p.setName(key());p.setType("DISCOUNT");p.setAudience("ALL");p.setRate(bd("0.80"));p.setEnabled(true);pricing.savePromotion(null,p);Long id=pricing.promotions().stream().filter(x->x.getName().equals(p.getName())).findFirst().orElseThrow().getId();login(sales);pricing.save(order,request(10,List.of(id)));return id;}
 Long applyPrice(String amount){return id(approvals.price(new ApprovalService.PriceRequest(order,bd(amount),"长期采购协商价格",manager)));}
 String status(Long id){return db.queryForObject("SELECT status FROM crm_approval WHERE id=?",String.class,id);}
 int reserved(){return db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,product);}

 void configure(String type,ApprovalSettingsService.Level... levels){login(admin);int rev=db.queryForObject("SELECT revision FROM crm_approval_rule WHERE business_type=?",Integer.class,type);settings.rule(type,new ApprovalSettingsService.RuleRequest(rev,bd("0.85"),2,4,List.of(levels),"按实际业务设置分级审批"));}
 ApprovalSettingsService.Level level(String role,String min){return new ApprovalSettingsService.Level(role,bd(min));}
 Long applyConfirmed(){login(sales);pricing.confirm(order);return applyPrice("90");}


 @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
 String token(Long person){return "Bearer "+jwt.generate(person,"acceptance","验收账号");}
 com.fasterxml.jackson.databind.JsonNode send(Long person,String path,Object payload)throws Exception{
  var result=mvc.perform(post(path).header("Authorization",token(person)).contentType("application/json").content(json.writeValueAsString(payload))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(jsonPath("$.code").value(200)).andReturn();
  return json.readTree(result.getResponse().getContentAsString()).get("data");
 }
 void reject(Long person,String path,Object payload)throws Exception{mvc.perform(post(path).header("Authorization",token(person)).contentType("application/json").content(json.writeValueAsString(payload))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is4xxClientError());}
 // Automatic assignment may select an existing employee rather than the newly created fixture.
 Long assignedDirector(Long aid){Long person=((Number)stages.steps(aid).get(1).get("approver_id")).longValue();assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE er.employee_id=? AND r.code='ROLE_SALES_DIRECTOR'",Integer.class,person));return person;}
 void approve(Long person,Long aid,int step)throws Exception{send(person,"/api/approvals/"+aid+"/approve",new ApprovalService.Decision(true,"核对单据及实际业务后同意",step));}
 Long approvalId(String type,Long reference){return db.queryForObject("SELECT id FROM crm_approval WHERE business_type=? AND reference_id=? ORDER BY id DESC LIMIT 1",Long.class,type,reference);}
 @Test void completeOrderAcrossRolesThroughHttpAndReconcileMoneyAndStock()throws Exception{
  Long director=employee("ROLE_SALES_DIRECTOR",null),warehouse=employee("ROLE_PRODUCT_ADMIN",null);
  Long operator=employee("ROLE_OPERATOR",null);
  var leadRequest=new com.crm.lead.LeadRequest("民宿补货需求"+key(),"江南民宿"+key(),"13800001234","展会","新线索",null,null,null);
  reject(sales,"/api/leads",leadRequest);
  reject(manager,"/api/leads",leadRequest);
  Long lead=send(operator,"/api/leads",leadRequest).get("id").asLong();
  assertEquals(1,db.queryForObject("SELECT in_pool FROM crm_lead WHERE id=?",Integer.class,lead));
  reject(manager,"/api/leads/"+lead+"/assign",Map.of("employeeId",sales));
  send(operator,"/api/leads/"+lead+"/assign",Map.of("employeeId",sales));
  reject(other,"/api/leads/"+lead+"/convert",Map.of());
  customer=send(sales,"/api/leads/"+lead+"/convert",Map.of()).get("id").asLong();
  assertEquals(customer,db.queryForObject("SELECT converted_customer_id FROM crm_lead WHERE id=?",Long.class,lead));
  assertEquals(sales,db.queryForObject("SELECT owner_id FROM crm_customer WHERE id=?",Long.class,customer));
  order=send(sales,"/api/sales-orders",request(10,List.of())).get("id").asLong();
  configure("PRICE_CHANGE",level("MANAGER","0"),level("DIRECTOR","0"));configure("RETURN",level("MANAGER","0"),level("DIRECTOR","0"));configure("REFUND",level("FINANCE","0"),level("DIRECTOR","0"));
  send(sales,"/api/sales-orders/"+order+"/confirm",Map.of());
  Long price=send(sales,"/api/approvals/price",new ApprovalService.PriceRequest(order,bd("90"),"长期合作协商价格",manager)).get("id").asLong();
  reject(sales,"/api/approvals/"+price+"/approve",new ApprovalService.Decision(true,"不能自审",1));
  approve(manager,price,1);assertEquals(bd("100.00"),db.queryForObject("SELECT payable_amount FROM crm_sales_order WHERE id=?",BigDecimal.class,order));approve(assignedDirector(price),price,2);
  var shipment=new InventoryService.Shipment(key(),"顺丰",key(),"分批交付",List.of(new InventoryService.Line(product,4)));
  reject(director,"/api/sales-orders/"+order+"/shipments",shipment);send(warehouse,"/api/sales-orders/"+order+"/shipments",shipment);
  var receipt=new AccountService.Receipt(key(),bd("90"),LocalDate.now(),"银行转账",key(),"核实银行到账",null);
  reject(sales,"/api/sales-orders/"+order+"/account/receipts",receipt);send(finance,"/api/sales-orders/"+order+"/account/receipts",receipt);
  send(sales,"/api/sales-orders/"+order+"/returns",new ReturnService.Application(key(),"客户调整采购数量",List.of(new ReturnService.Line(product,2)),bd("18")));
  Long rid=db.queryForObject("SELECT id FROM crm_order_return WHERE order_id=?",Long.class,order),ret=approvalId("RETURN",rid);
  approve(manager,ret,1);assertEquals("待审核",db.queryForObject("SELECT status FROM crm_order_return WHERE id=?",String.class,rid));approve(assignedDirector(ret),ret,2);
  var inspection=new ReturnService.Inspection("验收合格，实际退回两件",List.of(new ReturnService.InspectionLine(product,2,2)),inspectionVersion(rid));
  reject(sales,"/api/sales-orders/"+order+"/returns/"+rid+"/inspect",inspection);send(warehouse,"/api/sales-orders/"+order+"/returns/"+rid+"/inspect",inspection);
  Long refund=approvalId("REFUND",rid),assignedFinance=((Number)stages.steps(refund).get(0).get("approver_id")).longValue();
  var settlement=new ReturnService.Refund("银行转账",key(),"按银行退款凭证登记",bd("18"));
  reject(finance,"/api/sales-orders/"+order+"/returns/"+rid+"/refund",settlement);approve(assignedFinance,refund,1);approve(assignedDirector(refund),refund,2);
  reject(director,"/api/sales-orders/"+order+"/returns/"+rid+"/refund",settlement);send(finance,"/api/sales-orders/"+order+"/returns/"+rid+"/refund",settlement);
  login(finance);var balance=accounts.account(order);assertEquals(bd("72.00"),balance.get("net_amount"));assertEquals(bd("90.00"),balance.get("received_amount"));assertEquals(bd("18.00"),balance.get("refunded_amount"));assertEquals(bd("0.00"),balance.get("outstanding_amount"));
  assertEquals(98,db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,product));assertEquals(6,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,product));
  assertEquals("已完成",db.queryForObject("SELECT status FROM crm_order_return WHERE id=?",String.class,rid));assertEquals("已执行",status(refund));
  reject(finance,"/api/sales-orders/"+order+"/returns/"+rid+"/refund",settlement);assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM crm_order_refund WHERE return_id=?",Integer.class,rid));
 }
 @Test void departmentScopeAndDirectorReadScopeHoldAtHttpBoundary()throws Exception{
  Long director=employee("ROLE_SALES_DIRECTOR",null);
  mvc.perform(get("/api/sales-orders/"+order).header("Authorization",token(outsider))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is4xxClientError());
  mvc.perform(get("/api/sales-orders/"+order).header("Authorization",token(other))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is4xxClientError());
  for(Long reader:List.of(manager,director,finance))mvc.perform(get("/api/sales-orders/"+order).header("Authorization",token(reader))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(jsonPath("$.data.id").value(order));
  mvc.perform(get("/api/roles").header("Authorization",token(director))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  mvc.perform(get("/api/targets").header("Authorization",token(director))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(jsonPath("$.data.canManage").value(true));
 }
 @Test void revokedEmployeeSessionCannotContinueBusinessOperations()throws Exception{
  String saved=token(sales);db.update("UPDATE sys_employee SET employment_status=0 WHERE id=?",sales);
  mvc.perform(get("/api/sales-orders/"+order).header("Authorization",saved)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
  assertEquals("草稿",db.queryForObject("SELECT status FROM crm_sales_order WHERE id=?",String.class,order));
 }
 int inspectionVersion(Long rid){return db.queryForObject("SELECT inspection_revision FROM crm_order_return WHERE id=?",Integer.class,rid);}
}
