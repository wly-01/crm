package com.crm.auth;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @Transactional
class NavigationAccessIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JwtUtil jwt; @Autowired JdbcTemplate db;
 @Test void operatorCanLoadNavigationButCannotManagePermissions() throws Exception {
  String code=UUID.randomUUID().toString();
  db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status) VALUES(?,?,?,'test',1)",code,code,code);
  Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,code);
  db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_OPERATOR'",id);
  String token="Bearer "+jwt.generate(id,code,code);
  mvc.perform(get("/api/permissions/tree").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray());
  mvc.perform(post("/api/permissions").header("Authorization",token).contentType("application/json").content("{}")).andExpect(status().isForbidden());
  mvc.perform(delete("/api/permissions/1").header("Authorization",token)).andExpect(status().isForbidden());
  mvc.perform(get("/api/leads").header("Authorization",token)).andExpect(status().isOk());
  mvc.perform(get("/api/permissions/tree")).andExpect(status().isUnauthorized());
 }
}
