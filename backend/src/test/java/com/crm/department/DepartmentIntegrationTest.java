package com.crm.department;

import com.crm.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DepartmentIntegrationTest {
    @Autowired DepartmentService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @org.springframework.test.context.bean.override.mockito.MockitoBean com.crm.auth.AuthInterceptor auth;
    @org.junit.jupiter.api.BeforeEach
    void allowTestRequests() throws Exception {
        org.mockito.Mockito.when(auth.preHandle(org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any())).thenReturn(true);
    }

    @Test
    void managerDetailsUseEmployeeIdAndReflectUpdatedName() {
        String no=code();
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,position,mobile) VALUES(?,?,?,?,?,?)",no,no,"test-only","同名负责人","部门主管","13800138000");
        Long employeeId=jdbc.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,no);
        var department=service.create(new DepartmentRequest(null,"负责人测试部门","伪造姓名",employeeId));
        assertEquals("同名负责人",department.getManager());
        assertEquals(employeeId,department.getManagerId());
        assertEquals("部门主管",service.managerInfo(department.getId()).position());
        assertEquals("13800138000",service.managerInfo(department.getId()).phone());
        jdbc.update("UPDATE sys_employee SET name=? WHERE id=?","新姓名",employeeId);
        assertEquals("新姓名",service.managerInfo(department.getId()).name());
    }

    private DepartmentRequest request(Long parentId, String code) {
        return new DepartmentRequest(parentId, code, "测试负责人");
    }

    private String code() {
        return "test_" + UUID.randomUUID();
    }

    @Test
    void crudAndHierarchy() {
        var root = service.create(request(null, code()));
        var child = service.create(request(root.getId(), code()));
        assertTrue(service.tree().stream().anyMatch(d -> d.getId().equals(root.getId())
                && d.getChildren().stream().anyMatch(c -> c.getId().equals(child.getId()))));
        assertThrows(BusinessException.class, () -> service.update(root.getId(), request(child.getId(), root.getCode())));
        assertThrows(BusinessException.class, () -> service.delete(root.getId()));
        jdbc.update("UPDATE sys_department SET sort_order=5,status=0 WHERE id=?", child.getId());
        var updated = service.update(child.getId(), new DepartmentRequest(0L, "调整部门", "新负责人"));
        assertNull(updated.getParentId());
        assertEquals("调整部门", updated.getName());
        assertEquals(0, updated.getStatus());
        assertEquals(5, updated.getSortOrder());
        assertEquals(child.getCode(), updated.getCode());
        assertEquals("新负责人", updated.getManager());
        service.delete(child.getId());
        service.delete(root.getId());
        assertThrows(BusinessException.class, () -> service.detail(root.getId()));
    }

    @Test
    void employeePreventsDeletion() {
        var department = service.create(request(null, code()));
        var employeeCode = code();
        jdbc.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,department_id) VALUES(?,?,?,?,?)",
                employeeCode, employeeCode, "test-only", "测试员工", department.getId());
        assertThrows(BusinessException.class, () -> service.delete(department.getId()));
        assertEquals(1L, service.detail(department.getId()).getMemberCount());
        jdbc.update("UPDATE sys_employee SET employment_status=0 WHERE department_id=?", department.getId());
        assertEquals(0L, service.detail(department.getId()).getMemberCount());
        assertThrows(BusinessException.class, () -> service.delete(department.getId()));
    }

    @Test
    void searchPreservesAncestorPath() {
        var root = service.create(request(0L, code()));
        var child = service.create(request(root.getId(), code()));
        service.create(request(root.getId(), code()));
        var result = service.tree(child.getName());
        assertEquals(1, result.size());
        assertEquals(root.getId(), result.get(0).getId());
        assertEquals(1, result.get(0).getChildren().size());
        assertEquals(child.getId(), result.get(0).getChildren().get(0).getId());
        assertTrue(service.tree(code()).isEmpty());
    }

    @Test
    void httpResponseAndValidation() throws Exception {
        mvc.perform(get("/api/departments")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(post("/api/departments").contentType("application/json")
                .content("{\"name\":\"\",\"code\":\"test\",\"sortOrder\":0,\"status\":1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void pageFormWorksThroughHttp() throws Exception {
        var response = mvc.perform(post("/api/departments").contentType("application/json")
                .content("{\"parentId\":0,\"name\":\"页面新增部门\",\"manager\":\"张三\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.manager").value("张三"))
                .andExpect(jsonPath("$.data.memberCount").value(0))
                .andExpect(jsonPath("$.data.createTime").isString())
                .andExpect(jsonPath("$.data.code").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        var id = json.readTree(response).path("data").path("id").asLong();
        mvc.perform(put("/api/departments/{id}", id).contentType("application/json")
                .content("{\"parentId\":null,\"name\":\"修改部门\",\"manager\":\"李四\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("修改部门"));
        mvc.perform(get("/api/departments/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.manager").value("李四"));
        mvc.perform(delete("/api/departments/{id}", id)).andExpect(status().isOk());
    }

    @Test
    void invalidParentAndSelfParentAreRejected() {
        var department = service.create(request(null, code()));
        assertThrows(BusinessException.class,
                () -> service.update(department.getId(), request(department.getId(), code())));
        assertThrows(BusinessException.class, () -> service.create(request(Long.MAX_VALUE, code())));
    }
}
