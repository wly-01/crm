package com.crm.auth;

import com.crm.order.*;
import com.crm.lead.*;
import com.crm.customer.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class BusinessModulesIntegrationTest {
    @Autowired LeadService leads;
    @Autowired org.springframework.jdbc.core.JdbcTemplate db;
    @Autowired CustomerService customers;
    @Autowired OrderService orders;
    @MockitoBean BusinessAccess access;
    @BeforeEach void adminScope(){when(access.admin()).thenReturn(true);}
    String unique() { return "test_"+UUID.randomUUID(); }

    @Test void leadConversionIsSingleUse() {
        when(access.operator()).thenReturn(true);
        when(access.canCreateLead()).thenReturn(true);
        var lead=leads.create(new LeadRequest(unique(),"酒店","13800138000","展会",null,null,null,null));
        Long owner=db.queryForObject("SELECT er.employee_id FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE r.code='ROLE_ADMIN' LIMIT 1",Long.class);
        db.update("UPDATE crm_lead SET in_pool=0,owner_id=? WHERE id=?",owner,lead.getId());
        var customer=leads.convert(lead.getId());
        assertEquals(lead.getName(),customer.getName());
        assertEquals("已转化",leads.detail(lead.getId()).getStatus());
        assertThrows(com.crm.common.BusinessException.class,()->leads.convert(lead.getId()));
    }

    @Test void productCustomerContractAndPayment() {
        var product=orders.createProduct(new ProductRequest(unique(),"耗材",unique(),new BigDecimal("12.50"),"件","在售",null));
        assertEquals(0,orders.productDetail(product.getId()).getPrice().compareTo(new BigDecimal("12.50")));
        var customer=customers.create(new CustomerRequest(unique(),null,null,"采购员","13800138000",null,null,null));
        var contract=orders.createContract(new ContractRequest(unique(),customer.getId(),"伪造名称",new BigDecimal("100"),"待签署",null,null,null));
        assertEquals(customer.getName(),contract.getCustomer());
        var payment=orders.createPayment(new PaymentRequest(contract.getNo(),customer.getName(),new BigDecimal("100"),new BigDecimal("50"),"待回款",null));
        assertThrows(com.crm.common.BusinessException.class,()->orders.deleteContract(contract.getId()));
        assertThrows(com.crm.common.BusinessException.class,()->orders.createPayment(new PaymentRequest(contract.getNo(),customer.getName(),new BigDecimal("100"),new BigDecimal("101"),null,null)));
        orders.deletePayment(payment.getId());
        orders.deleteContract(contract.getId());
        customers.delete(customer.getId());
        orders.deleteProduct(product.getId());
    }
}
