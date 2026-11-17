package com.crm.auth;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class LoginIdentifierIntegrationTest {
 @Autowired AuthService auth; @Autowired JdbcTemplate db;
 @Test void employeeNumberUsernameAndMobileMatchSameAccount() {
  String key=UUID.randomUUID().toString(),no="E"+key,username="u"+key;
  String phone="199"+String.format("%08d",Math.abs(key.hashCode())%100000000);
  db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,mobile,status,employment_status) VALUES(?,?,?,?,?,1,1)",no,username,PasswordUtil.encode("abc12345"),"账号登录验证",phone);
  Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);
  for(String identifier:new String[]{no,username,phone}) {
   var user=(LoginUserInfo)auth.login(new LoginRequest(" "+identifier+" ","abc12345")).get("user");
   assertEquals(id,user.id());assertEquals(no,user.employeeNo());
  }
  assertNotNull(db.queryForObject("SELECT last_login_at FROM sys_employee WHERE id=?",java.sql.Timestamp.class,id));
  assertThrows(BusinessException.class,()->auth.login(new LoginRequest(phone,"wrong")));
  db.update("UPDATE sys_employee SET status=0 WHERE id=?",id);
  assertThrows(BusinessException.class,()->auth.login(new LoginRequest(phone,"abc12345")));
 }
}
