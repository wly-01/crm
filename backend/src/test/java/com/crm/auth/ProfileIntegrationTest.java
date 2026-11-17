package com.crm.auth;

import com.crm.employee.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProfileIntegrationTest {
    @Autowired AuthService service;
    @Autowired AvatarController avatar;
    @Autowired EmployeeService employees;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    Long id;
    @BeforeEach void setup() {
        String no="profile_"+UUID.randomUUID();
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,position) VALUES(?,?,?,?,?)",no,no,"test-only","员工","销售专员");
        id=jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);
        var login=new LoginUser();login.setEmployeeId(id);login.setEmployeeNo(no);LoginContext.set(login);
    }
    @AfterEach void clear() { LoginContext.clear(); }
    @Test void profileCannotChangeEmploymentFieldsOrAnotherEmployee() throws Exception {
        String body="""
            {"name":"新姓名","phone":"13800138000","email":"new@example.com","remark":"个人备注",
             "position":"总经理","employeeNo":"admin","departmentId":999,"roleIds":[1],"id":1}
            """;
        var result=service.updateProfile(json.readValue(body,UpdateProfileRequest.class));
        assertEquals("新姓名",result.name());assertEquals("销售专员",result.position());
        assertEquals("个人备注",result.remark());assertEquals(id,result.id());
        assertNotEquals("admin",result.employeeNo());assertEquals("13800138000",result.phone());
    }
    @Test void ordinaryEmployeeCannotUseEmployeeManagement() {
        assertThrows(com.crm.common.BusinessException.class,()->employees.delete(id));
    }
    @Test void superAdminCanChangeEmployeeCodeAndPosition() throws Exception {
        Long roleId=jdbc.queryForObject("SELECT id FROM sys_role WHERE code='ROLE_ADMIN'",Long.class);
        jdbc.update("INSERT INTO sys_employee_role(employee_id,role_id) VALUES(?,?)",id,roleId);
        String newCode="changed_"+UUID.randomUUID();
        var request=json.readValue("{\"name\":\"员工\",\"employeeNo\":\""+newCode+"\",\"position\":\"主管\",\"roleIds\":["+roleId+"]}",EmployeeRequest.class);
        var updated=employees.update(id,request);
        assertEquals(newCode,updated.getEmployeeNo());
        assertEquals("主管",updated.getPosition());
        assertEquals(newCode,service.info().employeeNo());
    }
    @Test void avatarPersistsAndRejectsNonImage() throws Exception {
        var bytes=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20,20,BufferedImage.TYPE_INT_RGB),"png",bytes);
        var response=avatar.upload(new MockMultipartFile("file","avatar.png","image/png",bytes.toByteArray()));
        assertTrue(response.data().startsWith("data:image/png;base64,"));
        assertNull(service.info().avatar());
        var request=json.readValue("{\"name\":\"员工\",\"phone\":\"13800138000\",\"avatar\":\""+response.data()+"\"}",UpdateProfileRequest.class);
        service.updateProfile(request);
        assertEquals(response.data(),service.info().avatar());
        assertThrows(com.crm.common.BusinessException.class,()->avatar.upload(new MockMultipartFile("file","bad.png","image/png",new byte[]{1,2,3})));
    }
    @Test void invalidAvatarDoesNotSaveBasicInfo() throws Exception {
        var request=json.readValue("{\"name\":\"不应保存\",\"phone\":\"13800138000\",\"avatar\":\"bad-image\"}",UpdateProfileRequest.class);
        assertThrows(com.crm.common.BusinessException.class,()->service.updateProfile(request));
        assertEquals("员工",service.info().name());
    }
}
