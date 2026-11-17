package com.crm.auth;

import org.junit.jupiter.api.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BusinessAccessTest {
    AuthMapper mapper = mock(AuthMapper.class);
    DataScopeMapper scope=mock(DataScopeMapper.class);
    BusinessAccess access = new BusinessAccess(mapper,scope);
    @BeforeEach void login() {
        var user = new LoginUser(); user.setEmployeeId(10L); LoginContext.set(user);
    }
    @AfterEach void cleanup() { LoginContext.clear(); }
    @Test void salespersonCannotModifyProductsOrSeeOthersLeads() {
        when(mapper.findRolesByEmployeeId(10L)).thenReturn(List.of("销售人员"));
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_SALESPERSON"));
        assertTrue(access.allowed("/api/products","GET"));
        assertFalse(access.allowed("/api/products/1","DELETE"));
        assertFalse(access.allowed("/api/products/1","PUT"));
        assertFalse(access.allowed("/api/product-units/1","PUT"));
        assertFalse(access.allowed("/api/product-categories","POST"));
        assertFalse(access.allowed("/api/employees/10","PUT"));
        assertFalse(access.canAssignPool());
        assertFalse(access.canCreateLead());
        assertFalse(access.allowed("/api/leads","POST"));
        assertTrue(access.canReadLead(10L));
        assertFalse(access.canReadLead(11L));
        assertFalse(access.canReadLead(null));
        assertThrows(com.crm.common.BusinessException.class,access::requireOperator);
    }
    @Test void productAdminCanMaintainProducts() {
        when(mapper.findRolesByEmployeeId(10L)).thenReturn(List.of("商品管理员"));
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_PRODUCT_ADMIN"));
        assertTrue(access.allowed("/api/products","POST"));
        assertTrue(access.allowed("/api/products/1","DELETE"));
    }
    @Test void renamedBusinessRoleStillWorksByCode() {
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_PRODUCT_ADMIN"));
        when(mapper.findRolesByEmployeeId(10L)).thenReturn(List.of("产品资料主管"));
        assertTrue(access.allowed("/api/products","POST"));
    }
    @Test void salesManagerHasLeadManagementButNotSystemManagement() {
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_SALES_MANAGER"));
        assertFalse(access.canAssignPool());
        assertFalse(access.canCreateLead());
        assertFalse(access.allowed("/api/leads","POST"));
        assertDoesNotThrow(access::requireOperator);
        when(scope.managedEmployees(10L)).thenReturn(List.of(10L,11L));
        assertFalse(access.canReadLead(null));assertTrue(access.canReadLead(11L));assertFalse(access.canReadLead(12L));
        assertFalse(access.allowed("/api/products/1","DELETE"));
        assertFalse(access.allowed("/api/employees/10","PUT"));
    }
    @Test void adminCanCreateLead() {
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_ADMIN"));
        assertTrue(access.canCreateLead());assertTrue(access.allowed("/api/leads","POST"));
    }
    @Test void operatorCanAssignAndReadAllLeads() {
        when(mapper.findRolesByEmployeeId(10L)).thenReturn(List.of("运营人员"));
        when(mapper.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_OPERATOR"));
        assertTrue(access.canCreateLead());assertTrue(access.allowed("/api/leads","POST"));
        assertDoesNotThrow(access::requireOperator);
        assertTrue(access.canReadLead(null));
        assertTrue(access.canReadLead(11L));
    }
}
