package com.crm.employee;

import com.crm.auth.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class EmployeePageIntegrationTest {
    @Autowired JdbcTemplate db; @Autowired EmployeeService employees;
    @Autowired JwtUtil jwt; @Autowired MockMvc mvc;
    Long department, child, admin;
    String key;
    @BeforeEach void setup() {
        key=UUID.randomUUID().toString();
        db.update("INSERT INTO sys_department(name,code) VALUES(?,?)",key,key);
        department=db.queryForObject("SELECT id FROM sys_department WHERE code=?",Long.class,key);
        db.update("INSERT INTO sys_department(name,code,parent_id) VALUES(?,?,?)",key+"child",key+"child",department);
        child=db.queryForObject("SELECT id FROM sys_department WHERE code=?",Long.class,key+"child");
        for(int i=0;i<13;i++) {
            String no=key+"-"+i;
            db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,department_id,status,employment_status) VALUES(?,?,?,'test',?,1,1)",no,no,"分页员工"+i,i<7?department:child);
            Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);
            db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code IN ('ROLE_ADMIN','ROLE_SALESPERSON')",id);
            admin=id;
        }
    }
    @Test void databasePagesIncludeDescendantsAndBatchRoles() {
        var first=employees.page(1,10,"",department);
        var second=employees.page(2,10,"",department);
        assertEquals(13,first.total());assertEquals(10,first.items().size());assertEquals(3,second.items().size());
        assertTrue(first.items().stream().allMatch(e->e.getRoles().size()==2));
        var ids=new HashSet<Long>();first.items().forEach(e->ids.add(e.getId()));
        assertTrue(second.items().stream().noneMatch(e->ids.contains(e.getId())));
        assertEquals(6,employees.page(1,10,"",child).total());
        assertEquals(1,employees.page(1,10,key+"-12",department).total());
    }
    @Test void boundsAndLiteralSearchAreHandled() {
        assertEquals(2,employees.page(999,10,"",department).page());
        assertEquals(0,employees.page(1,10,"%",department).total());
        assertThrows(com.crm.common.BusinessException.class,()->employees.page(0,10,"",department));
        assertThrows(com.crm.common.BusinessException.class,()->employees.page(1,101,"",department));
    }
    @Test void endpointReturnsPageEnvelopeAndStillRequiresLogin() throws Exception {
        mvc.perform(get("/api/employees/page")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/employees/page").param("departmentId",department.toString())
                .header("Authorization","Bearer "+jwt.generate(admin,key,"分页员工")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(13))
                .andExpect(jsonPath("$.data.items.length()").value(10));
    }
    @AfterEach void clear(){LoginContext.clear();}
}
