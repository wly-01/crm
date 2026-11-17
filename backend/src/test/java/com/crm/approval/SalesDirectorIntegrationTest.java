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
class SalesDirectorIntegrationTest {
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

 @Autowired BusinessAccess access; @Autowired DataScope scope; @Autowired com.crm.target.TargetService targets; @Autowired ApprovalEngine engine;
 @Test void directorSeesCrossDepartmentBusinessButCannotAdministerSystem(){Long director=employee("ROLE_SALES_DIRECTOR",null);login(director);assertFalse(access.admin());assertTrue(scope.readOrder(sales));assertTrue(scope.writeCustomer(other));assertTrue(scope.readTarget(sales));assertTrue(targets.canManage());assertTrue(access.allowed("/api/targets","POST"));assertFalse(access.allowed("/api/employees","POST"));assertFalse(access.allowed("/api/roles","PUT"));assertFalse(access.allowed("/api/permissions","POST"));assertFalse(access.allowed("/api/payments","POST"));assertFalse(access.allowed("/api/inventory","POST"));assertFalse(access.canCreateLead());assertFalse(access.canAssignPool());assertTrue(access.canReadLead(other));assertTrue(pricing.manage());assertFalse(returns.canRefund());}
 @Test void directorRoleTakesPrecedenceOverCombinedManagerScope(){Long director=employee("ROLE_SALES_DIRECTOR",null);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_SALES_MANAGER'",director);login(director);assertTrue(scope.readOrder(sales));assertTrue(scope.writeCustomer(sales));assertTrue(scope.readTarget(sales));login(outsider);assertFalse(scope.readOrder(sales));}
 @Test void directorCompletesSecondLevelWithoutChangingStock(){Long director=employee("ROLE_SALES_DIRECTOR",null);configure("PRICE_CHANGE",level("MANAGER","0"),level("DIRECTOR","0"));Long aid=applyConfirmed();assertEquals(director,((Number)stages.steps(aid).get(1).get("approver_id")).longValue());login(director);assertEquals(false,approvals.detail(aid).get("canReview"));assertTrue(approvals.list("all").stream().anyMatch(a->id(a).equals(aid)));assertThrows(BusinessException.class,()->approvals.review(aid,new ApprovalService.Decision(true,"不能跳过经理",1)));login(manager);approvals.review(aid,new ApprovalService.Decision(true,"经理同意",1));login(director);assertEquals(true,approvals.detail(aid).get("canReview"));approvals.review(aid,new ApprovalService.Decision(true,"总监复核同意",2));assertEquals("已执行",status(aid));assertEquals(bd("90.00"),pricing.detail(order).get("payable_amount"));assertEquals(10,reserved());}
 @Test void directorCannotReviewOwnApplicationOrOtherDirectorsAssignment(){Long director=employee("ROLE_SALES_DIRECTOR",null),another=employee("ROLE_SALES_DIRECTOR",null);configure("PRICE_CHANGE",level("DIRECTOR","0"));login(sales);pricing.confirm(order);login(director);Long aid=id(approvals.price(new ApprovalService.PriceRequest(order,bd("90"),"客户采购协商",another)));assertEquals(false,approvals.detail(aid).get("canReview"));assertThrows(BusinessException.class,()->approvals.review(aid,new ApprovalService.Decision(true,"不能自审")));login(another);approvals.review(aid,new ApprovalService.Decision(true,"独立复核"));assertEquals("已执行",status(aid));}
 @Test void directorDelegationRequiresAnotherDirector(){Long director=employee("ROLE_SALES_DIRECTOR",null),another=employee("ROLE_SALES_DIRECTOR",null);login(director);var start=java.time.LocalDateTime.now();assertThrows(BusinessException.class,()->settings.delegation(new ApprovalSettingsService.DelegationRequest(director,manager,start,start.plusHours(2),"不能向经理下放总监审批")));settings.delegation(new ApprovalSettingsService.DelegationRequest(director,another,start,start.plusHours(2),"出差期间同级代办"));assertEquals(true,settings.settings().get("canDelegate"));assertFalse((Boolean)settings.settings().get("admin"));}
 @Test void directorCannotChangeApprovalRules(){Long director=employee("ROLE_SALES_DIRECTOR",null);login(director);int rev=db.queryForObject("SELECT revision FROM crm_approval_rule WHERE business_type='PRICE_CHANGE'",Integer.class);assertThrows(BusinessException.class,()->settings.rule("PRICE_CHANGE",new ApprovalSettingsService.RuleRequest(rev,bd("0.85"),48,96,List.of(level("DIRECTOR","0")),"业务人员不能改规则")));}
 @Test void directorCanCompleteReturnSecondLevel(){Long director=employee("ROLE_SALES_DIRECTOR",null);configure("RETURN",level("MANAGER","0"),level("DIRECTOR","0"));login(sales);pricing.confirm(order);login(admin);inventory.ship(order,new InventoryService.Shipment(key(),"顺丰",key(),"",List.of(new InventoryService.Line(product,4))));login(sales);returns.apply(order,new ReturnService.Application(key(),"调整采购计划",List.of(new ReturnService.Line(product,2)),bd("20")));Long rid=db.queryForObject("SELECT id FROM crm_order_return WHERE order_id=?",Long.class,order);Long aid=db.queryForObject("SELECT id FROM crm_approval WHERE business_type='RETURN' AND reference_id=?",Long.class,rid);login(manager);approvals.review(aid,new ApprovalService.Decision(true,"经理同意",1));assertEquals("待审核",db.queryForObject("SELECT status FROM crm_order_return WHERE id=?",String.class,rid));login(director);approvals.review(aid,new ApprovalService.Decision(true,"总监同意",2));assertEquals("待收货",db.queryForObject("SELECT status FROM crm_order_return WHERE id=?",String.class,rid));assertFalse(returns.canRefund());}
 @Test void migrationCreatesRoleWithoutSystemMenus(){assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM sys_role WHERE code='ROLE_SALES_DIRECTOR' AND status=1",Integer.class));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM sys_role_permission rp JOIN sys_role r ON r.id=rp.role_id JOIN sys_permission p ON p.id=rp.permission_id WHERE r.code='ROLE_SALES_DIRECTOR' AND (p.code='setting' OR p.code LIKE 'setting:%')",Integer.class));}
}
