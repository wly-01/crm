package com.crm.auth;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class LeadBatchIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwt;
    @Autowired AuthService auth;
    Long source,target,outside;
    String sourceCode,token;
    String key(){return "batch_"+UUID.randomUUID();}
    Long department() {
        String code=key();jdbc.update("INSERT INTO sys_department(name,code) VALUES(?,?)",code,code);
        return jdbc.queryForObject("SELECT id FROM sys_department WHERE code=?",Long.class,code);
    }
    Long employee(Long dept,int status,String code) {
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,department_id,status) VALUES(?,?,?,?,?,?)",code,code,PasswordUtil.encode("abc12345"),code,dept,status);
        return jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,code);
    }
    Long lead(Long owner,int pool) {
        String name=key();jdbc.update("INSERT INTO crm_lead(name,status,owner_id,in_pool) VALUES(?,'新线索',?,?)",name,owner,pool);
        return jdbc.queryForObject("SELECT id FROM crm_lead WHERE name=?",Long.class,name);
    }
    @BeforeEach void setup() {
        Long dept=department();sourceCode=key();source=employee(dept,0,sourceCode);
        target=employee(dept,1,key());outside=employee(department(),1,key());
        jdbc.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_SALESPERSON'",target);
        token=jwt.generate(source,sourceCode,sourceCode);
    }
    String body(List<Long> ids,Long employee) {return "{\"leadIds\":"+ids+",\"employeeId\":"+employee+"}";}
    @Test void disabledEmployeeCanLoginOnlyToHandoverOwnLeads() throws Exception {
        Long first=lead(source,0),second=lead(source,0);
        assertThrows(com.crm.common.BusinessException.class,()->auth.login(new LoginRequest(sourceCode,"abc12345")));
        mvc.perform(get("/api/products").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/leads/handover").header("Authorization","Bearer "+token).contentType("application/json").content(body(List.of(first,second),target))).andExpect(status().isUnauthorized());
    }
    @Test void disabledSessionCannotTransferAnyOwnership() throws Exception {
        Long mine=lead(source,0),other=lead(outside,0);
        mvc.perform(post("/api/leads/handover").header("Authorization","Bearer "+token).contentType("application/json").content(body(List.of(mine,other),target))).andExpect(status().isUnauthorized());
        assertEquals(source,jdbc.queryForObject("SELECT owner_id FROM crm_lead WHERE id=?",Long.class,mine));
    }

    @Test void operatorCanBatchAssignPoolAndCannotReassignNonPoolRows() throws Exception {
        Long admin=jdbc.queryForObject("SELECT er.employee_id FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE r.code='ROLE_ADMIN' LIMIT 1",Long.class);
        String adminToken=jwt.generate(admin,"admin","管理员");
        Long first=lead(null,1),second=lead(null,1),assigned=lead(outside,0);
        mvc.perform(post("/api/leads/pool/assign").header("Authorization","Bearer "+adminToken).contentType("application/json").content(body(List.of(first,assigned),target))).andExpect(status().isBadRequest());
        assertEquals(1,jdbc.queryForObject("SELECT in_pool FROM crm_lead WHERE id=?",Integer.class,first));
        mvc.perform(post("/api/leads/pool/assign").header("Authorization","Bearer "+adminToken).contentType("application/json").content(body(List.of(first,second),target))).andExpect(status().isOk());
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM crm_lead WHERE id IN (?,?) AND owner_id=? AND in_pool=0",Integer.class,first,second,target));
    }
}
