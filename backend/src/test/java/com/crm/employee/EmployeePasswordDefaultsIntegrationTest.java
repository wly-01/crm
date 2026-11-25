package com.crm.employee;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @Transactional
class EmployeePasswordDefaultsIntegrationTest {
    @Autowired EmployeeService employees;
    @Autowired AuthService auth;
    @Autowired JdbcTemplate db;
    Long role;
    String phone;
    @BeforeEach void setup() {
        String key=UUID.randomUUID().toString();
        db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status,employment_status) VALUES(?,?,?,'test',1,1)",key,key,key);
        Long admin=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);
        db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_ADMIN'",admin);
        role=db.queryForObject("SELECT id FROM sys_role WHERE code='ROLE_SALESPERSON'",Long.class);
        long next=admin;
        do {phone="139"+String.format("%08d",next++%100000000L);}
        while(db.queryForObject("SELECT COUNT(*) FROM sys_employee WHERE mobile=? OR username=?",Integer.class,phone,phone)>0);
        var user=new LoginUser();user.setEmployeeId(admin);LoginContext.set(user);
    }
    @AfterEach void clear(){LoginContext.clear();}
    EmployeeRequest request(String password,String number) {
        return new EmployeeRequest("默认密码测试",number,phone,"staff@example.com",null,null,null,null,null,null,List.of(role),1,password);
    }
    String hash(Long id){return db.queryForObject("SELECT password_hash FROM sys_employee WHERE id=?",String.class,id);}
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings={"   "})
    void blankInitialPasswordIsHashedAndCanLogIn(String password) {
        var created=employees.create(request(password,UUID.randomUUID().toString()));
        String stored=hash(created.getId());
        assertNotEquals("123456",stored);assertTrue(PasswordUtil.matches("123456",stored));
        assertNotNull(auth.login(new LoginRequest(created.getEmployeeNo(),"123456")).get("token"));
    }
    @Test void explicitPasswordIsPreserved() {
        var created=employees.create(request("CustomPass123",UUID.randomUUID().toString()));
        assertTrue(PasswordUtil.matches("CustomPass123",hash(created.getId())));
        assertFalse(PasswordUtil.matches("123456",hash(created.getId())));
    }
    @ParameterizedTest @ValueSource(strings={"12345","123456789012345678901"})
    void invalidExplicitPasswordDoesNotCreateEmployee(String password) {
        String number=UUID.randomUUID().toString();
        assertThrows(BusinessException.class,()->employees.create(request(password,number)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM sys_employee WHERE employee_no=?",Integer.class,number));
    }
    @Test void blankEditPasswordNeverResetsExistingPassword() {
        var created=employees.create(request("CustomPass123",UUID.randomUUID().toString()));
        String before=hash(created.getId());
        employees.update(created.getId(),request(null,created.getEmployeeNo()));
        assertEquals(before,hash(created.getId()));
        employees.update(created.getId(),request("",created.getEmployeeNo()));
        assertEquals(before,hash(created.getId()));
        employees.update(created.getId(),request("  ",created.getEmployeeNo()));
        assertEquals(before,hash(created.getId()));
    }
}
