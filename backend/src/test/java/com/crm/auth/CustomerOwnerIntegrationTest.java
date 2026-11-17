package com.crm.auth;
import com.crm.customer.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class CustomerOwnerIntegrationTest {
 @Autowired CustomerService customers; @Autowired JdbcTemplate db;
 @BeforeEach void admin(){Long id=db.queryForObject("SELECT er.employee_id FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE r.code='ROLE_ADMIN' LIMIT 1",Long.class);var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void nameResolvesEmployeeIdAndIdControlsStoredName() {
  String key=UUID.randomUUID().toString();
  db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status) VALUES(?,?,?,'hash',1)",key,key,key);
  Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);
  var c=customers.create(new CustomerRequest(key,"民宿运营","A","陈经理","13800000000",null,key,"客房采购"));
  assertEquals(id,c.getOwnerId());assertEquals(key,c.getOwnerName());
  var changed=customers.update(c.getId(),new CustomerRequest(key,"民宿运营","A","陈经理","13800000000",id,"错误名称","客房采购"));
  assertEquals(key,changed.getOwnerName());
  assertThrows(BusinessException.class,()->customers.create(new CustomerRequest(key,"民宿运营","A","陈经理","13800000000",null,"不存在"+key,null)));
 }
}
