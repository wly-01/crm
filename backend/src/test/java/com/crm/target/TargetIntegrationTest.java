package com.crm.target;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @Transactional
class TargetIntegrationTest {
 @Autowired TargetService service;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;@Autowired JwtUtil jwt;
 Long sales,manager;
 Long employee(String role){String key=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,department_id,status,employment_status) VALUES(?,?,?,'unused',24,1,1)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var user=new LoginUser();user.setEmployeeId(id);LoginContext.set(user);}
 TargetService.Request request(String period,LocalDate start){return new TargetService.Request(sales,"个人采购销售目标",period,start,new BigDecimal("80000"));}
 @BeforeEach void setup(){sales=employee("ROLE_SALESPERSON");manager=employee("ROLE_SALES_MANAGER");login(manager);}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void managerCanCreateUpdateAndDeleteButDuplicatePeriodIsRejected(){var r=request("月度",LocalDate.of(2090,1,1));Long id=service.save(null,r);assertEquals(24L,db.queryForObject("SELECT department_id FROM crm_sales_target WHERE id=?",Long.class,id));assertThrows(BusinessException.class,()->service.save(null,r));service.save(id,new TargetService.Request(sales,"更新目标","月度",r.startDate(),new BigDecimal("90000")));assertEquals(new BigDecimal("90000.00"),db.queryForObject("SELECT amount FROM crm_sales_target WHERE id=?",BigDecimal.class,id));service.delete(id);assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_sales_target WHERE id=?",Integer.class,id));}
 @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(strings={"ROLE_SALESPERSON","ROLE_OPERATOR","ROLE_FINANCE","ROLE_PRODUCT_ADMIN","ROLE_ORDER_SPECIALIST"})
 void otherRolesCannotCreateOrAlterTargets(String role)throws Exception{Long id=service.save(null,request("月度",LocalDate.of(2090,2,1)));Long user=employee(role);login(user);assertFalse(service.canManage());assertThrows(BusinessException.class,()->service.save(null,request("月度",LocalDate.of(2090,3,1))));assertThrows(BusinessException.class,()->service.delete(id));String token="Bearer "+jwt.generate(user,"employee","员工");mvc.perform(post("/api/targets").header("Authorization",token).contentType("application/json").content("{}")).andExpect(status().isForbidden());mvc.perform(get("/api/targets").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.canManage").value(false));}
 @Test void adminCanManageAndInvalidPeriodsCannotBeSaved(){login(employee("ROLE_ADMIN"));assertTrue(service.canManage());service.save(null,request("年度",LocalDate.of(2090,1,1)));assertThrows(BusinessException.class,()->service.save(null,request("季度",LocalDate.of(2090,2,1))));assertThrows(BusinessException.class,()->service.save(null,new TargetService.Request(manager,"错误金额","月度",LocalDate.of(2090,3,1),BigDecimal.ZERO)));}
 @Test void completedAmountUsesConfirmationDateAndExcludesDraftsAndCancelledOrders(){Long id=service.save(null,request("月度",LocalDate.of(2090,4,1)));Long cid=db.queryForObject("SELECT MIN(id) FROM crm_customer",Long.class);for(String status:List.of("已确认","草稿","已取消"))db.update("INSERT INTO crm_sales_order(order_no,customer_id,customer_name,owner_id,status,original_amount,discount_amount,payable_amount,request_json,discounts,created_at,confirmed_at) VALUES(?,?,'客户',?,?,1000,0,1000,'{}','[]','2090-03-01','2090-04-15')",UUID.randomUUID().toString(),cid,sales,status);var row=service.list().stream().filter(t->((Number)t.get("id")).longValue()==id).findFirst().orElseThrow();assertEquals(new BigDecimal("1000.00"),row.get("actual"));db.update("UPDATE crm_sales_order SET status='已取消' WHERE owner_id=?",sales);row=service.list().stream().filter(t->((Number)t.get("id")).longValue()==id).findFirst().orElseThrow();assertEquals(new BigDecimal("0.00"),row.get("actual"));}
 @Test void endpointSavesDatesAndDepartmentFromEmployeeRatherThanPage()throws Exception{String token="Bearer "+jwt.generate(manager,"manager","经理");mvc.perform(post("/api/targets").header("Authorization",token).contentType("application/json").content("{\"employeeId\":"+sales+",\"departmentId\":30,\"name\":\"销售目标\",\"period\":\"季度\",\"startDate\":\"2090-07-01\",\"amount\":300000}")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));assertEquals("2090-09-30",db.queryForObject("SELECT end_date FROM crm_sales_target WHERE employee_id=?",String.class,sales));assertEquals(24,db.queryForObject("SELECT department_id FROM crm_sales_target WHERE employee_id=?",Integer.class,sales));}
}
