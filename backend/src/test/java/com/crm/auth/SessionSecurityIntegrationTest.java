package com.crm.auth;

import com.crm.employee.EmployeeService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class SessionSecurityIntegrationTest {
    @Autowired JdbcTemplate db;
    @Autowired JwtUtil jwt;
    @Autowired AuthService auth;
    @Autowired EmployeeService employees;
    @Autowired MockMvc mvc;
    Long employee;
    String number;

    @BeforeEach void setup() {
        number = UUID.randomUUID().toString();
        db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status,employment_status) VALUES(?,?,?,?,1,1)",
                number, number, "会话测试", PasswordUtil.encode("OldPass123"));
        employee = db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?", Long.class, number);
        db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_ADMIN'", employee);
        var user = new LoginUser(); user.setEmployeeId(employee); LoginContext.set(user);
    }
    @AfterEach void clear() { LoginContext.clear(); }
    String token() { return jwt.generate(employee, number, "会话测试"); }
    void check(String token, int expected) throws Exception {
        mvc.perform(get("/api/auth/info").header("Authorization", "Bearer " + token)).andExpect(status().is(expected));
    }
    @Test void changingPasswordInvalidatesAllOldSessionsAndFreshLoginWorks() throws Exception {
        String first=token(), second=token();
        auth.changePassword(new ChangePasswordRequest("OldPass123", "NewPass123"));
        check(first,401); check(second,401);
        assertThrows(com.crm.common.BusinessException.class, ()->auth.login(new LoginRequest(number,"OldPass123")));
        String fresh = (String)auth.login(new LoginRequest(number,"NewPass123")).get("token");
        check(fresh,200);
    }
    @Test void administratorResetInvalidatesExistingTokenEvenForSamePassword() throws Exception {
        String old=token();
        employees.resetPassword(employee,"OldPass123","已核实身份");
        check(old,401); check(token(),200);
    }
    @Test void profileChangeDoesNotInvalidateSessionAndTokenDoesNotExposeHash() throws Exception {
        String old=token();
        db.update("UPDATE sys_employee SET name='新姓名' WHERE id=?",employee);
        check(old,200);
        var claims=jwt.parse(old);
        assertFalse(claims.toString().contains(db.queryForObject("SELECT password_hash FROM sys_employee WHERE id=?",String.class,employee)));
        assertNotNull(claims.get("credential"));
    }
}
