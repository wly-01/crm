package com.crm.auth;

import com.crm.common.BusinessException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PhoneLoginTest {
    @Test
    void currentEmployeeLoginRetainsRoles() {
        AuthMapper mapper = mock(AuthMapper.class);
        JwtUtil jwt = mock(JwtUtil.class);
        var employee = new LoginEmployee();
        employee.setId(1L);
        employee.setEmployeeNo("E001");
        employee.setName("销售");
        employee.setStatus(1);
        employee.setPasswordHash(PasswordUtil.encode("abc12345"));
        when(mapper.findForLogin("E001")).thenReturn(employee);
        when(mapper.findRolesByEmployeeId(1L)).thenReturn(java.util.List.of("销售人员"));
        when(mapper.findPermissionCodesByEmployeeId(1L)).thenReturn(java.util.List.of("product:list"));
        when(jwt.generate(1L,"E001","销售")).thenReturn("token");
        var service = new AuthService(mapper,jwt);
        assertEquals("token",service.login(new LoginRequest("E001","abc12345")).get("token"));
        assertThrows(BusinessException.class,()->service.login(new LoginRequest("E001","wrong")));
    }
}
