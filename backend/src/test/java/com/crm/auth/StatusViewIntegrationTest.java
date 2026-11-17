package com.crm.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class StatusViewIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Test void disabledAccountDisplaysResignedAndEnabledActiveAccountDisplaysEmployed() {
        String code="status_"+UUID.randomUUID();
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,status,employment_status) VALUES(?,?,?,?,0,1)",code,code,"test-only","测试员工");
        Long id=jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,code);
        assertEquals("离职",jdbc.queryForObject("SELECT status FROM v_employee_page WHERE id=?",String.class,id));
        jdbc.update("UPDATE sys_employee SET status=1 WHERE id=?",id);
        assertEquals("在职",jdbc.queryForObject("SELECT status FROM v_employee_page WHERE id=?",String.class,id));
        assertEquals("E59CA8E8818C",jdbc.queryForObject("SELECT HEX(status) FROM v_employee_page WHERE id=?",String.class,id));
        jdbc.update("UPDATE sys_employee SET employment_status=0 WHERE id=?",id);
        assertEquals("离职",jdbc.queryForObject("SELECT status FROM v_employee_page WHERE id=?",String.class,id));
    }
    @Test void roleStatusIsUtf8() {
        String code="status_"+UUID.randomUUID();
        jdbc.update("INSERT INTO sys_role(name,code,status) VALUES(?,?,1)","测试角色",code);
        Long id=jdbc.queryForObject("SELECT id FROM sys_role WHERE code=?",Long.class,code);
        assertEquals("启用",jdbc.queryForObject("SELECT status FROM v_role_page WHERE id=?",String.class,id));
        jdbc.update("UPDATE sys_role SET status=0 WHERE id=?",id);
        assertEquals("停用",jdbc.queryForObject("SELECT status FROM v_role_page WHERE id=?",String.class,id));
    }
}
