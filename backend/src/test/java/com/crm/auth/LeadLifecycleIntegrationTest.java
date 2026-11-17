package com.crm.auth;
import com.crm.lead.*;
import com.crm.employee.EmployeeMapper;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class LeadLifecycleIntegrationTest {
 @Autowired JdbcTemplate db; @Autowired LeadService leads; @Autowired EmployeeMapper employees;
 Long sales,other,operator;
 Long employee(String role){String key=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,status) VALUES(?,?,?, ?,1)",key,key,"test",key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 Long pool(String reason){String key=UUID.randomUUID().toString();db.update("INSERT INTO crm_lead(name,in_pool,pool_reason,status) VALUES(?,1,?,'新线索')",key,reason);return db.queryForObject("SELECT id FROM crm_lead WHERE name=?",Long.class,key);}
 @BeforeEach void setup(){sales=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");operator=employee("ROLE_OPERATOR");}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void salesCannotCreateButCanClaimOverdue() {
  login(sales);
  assertThrows(BusinessException.class,()->leads.create(new LeadRequest("自拓","民宿","123","主动开发","新线索",other,null,null)));
  login(operator);
  var mine=leads.create(new LeadRequest("运营录入","民宿","123","主动开发","新线索",sales,null,null));
  login(sales);
  assertEquals(sales,mine.getOwnerId());
  Long overdue=pool("无人跟进超期"),released=pool("销售离职释放，急需尽快分配");
  assertTrue(leads.pool(null).stream().anyMatch(x->x.getId().equals(overdue)));
  assertFalse(leads.pool(null).stream().anyMatch(x->x.getId().equals(released)));
  assertThrows(BusinessException.class,()->leads.claim(released));
  assertEquals(sales,leads.claim(overdue).getOwnerId());
  assertThrows(BusinessException.class,()->leads.claim(overdue));
  assertThrows(BusinessException.class,()->leads.assign(mine.getId(),other));
  login(other);assertFalse(leads.list(null,null,null).stream().anyMatch(x->x.getId().equals(mine.getId())));
 }
 @Test void batchClaimValidatesWholeSelectionAndAssignsToCurrentSales() {
  login(sales);
  Long first=pool("无人跟进超期"),second=pool("无人跟进超期"),restricted=pool("销售离职释放，急需尽快分配");
  assertThrows(BusinessException.class,()->leads.batchClaim(List.of(first,restricted)));
  assertEquals(1,db.queryForObject("SELECT in_pool FROM crm_lead WHERE id=?",Integer.class,first));
  leads.batchClaim(List.of(first,second,first));
  assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM crm_lead WHERE id IN (?,?) AND owner_id=? AND in_pool=0 AND enter_pool_time IS NULL AND pool_reason IS NULL",Integer.class,first,second,sales));
  login(other);assertThrows(BusinessException.class,()->leads.batchClaim(List.of(first)));
  login(employee("ROLE_SALES_MANAGER"));assertThrows(BusinessException.class,()->leads.batchClaim(List.of(restricted)));
  login(operator);assertThrows(BusinessException.class,()->leads.batchClaim(List.of(restricted)));
 }
 @org.junit.jupiter.params.ParameterizedTest
 @org.junit.jupiter.params.provider.ValueSource(strings={"ROLE_OPERATOR","ROLE_SALES_MANAGER"})
 void operationsDistributesAndDepartureReleases(String role) {
  operator=employee(role);
  Long manager=operator;
  login(employee("ROLE_OPERATOR"));
  var created=leads.create(new LeadRequest("运营录入","民宿","123","展会","新线索",null,null,null));
  assertEquals(1,created.getInPool());
  login(manager);
  if(role.equals("ROLE_SALES_MANAGER")) assertThrows(BusinessException.class,()->leads.create(new LeadRequest("禁止新增","民宿","123","展会","新线索",null,null,null)));
  if(role.equals("ROLE_SALES_MANAGER")) {
   assertThrows(BusinessException.class,()->leads.batchAssign(List.of(created.getId()),sales,true));
   assertThrows(BusinessException.class,()->leads.assign(created.getId(),sales));
   login(employee("ROLE_OPERATOR"));
  }
  leads.batchAssign(List.of(created.getId()),sales,true);
  String no=db.queryForObject("SELECT employee_no FROM sys_employee WHERE id=?",String.class,sales);
  assertTrue(leads.list(null,null,null,no).stream().anyMatch(x->x.getId().equals(created.getId())));
  employees.releaseLeads(sales);
  var released=leads.detail(created.getId());assertNull(released.getOwnerId());assertEquals(1,released.getInPool());
  assertEquals("销售离职释放，急需尽快分配",released.getPoolReason());
  Long notSales=employee("ROLE_PRODUCT_ADMIN");
  assertThrows(BusinessException.class,()->leads.batchAssign(List.of(created.getId()),notSales,true));
  leads.batchAssign(List.of(created.getId()),other,true);
  assertEquals(other,leads.detail(created.getId()).getOwnerId());
 }
}
