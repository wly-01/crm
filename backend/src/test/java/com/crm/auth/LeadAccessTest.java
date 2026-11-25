package com.crm.auth;

import com.crm.lead.*;
import com.crm.customer.CustomerService;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class LeadAccessTest {
    LeadMapper mapper=mock(LeadMapper.class);
    BusinessAccess access=mock(BusinessAccess.class);
    AuthMapper employees=mock(AuthMapper.class);
    LeadService service=new LeadService(mapper,mock(com.crm.customer.FollowMapper.class),mock(DataScope.class),access,employees,mock(CustomerService.class));
    @Test void convertedLeadCannotBePooledOrReassigned() {
        var lead=new Lead();lead.setId(9L);lead.setStatus("已转化");lead.setInPool(0);lead.setOwnerId(10L);
        when(mapper.findById(9L)).thenReturn(lead);
        assertThrows(com.crm.common.BusinessException.class,()->service.toPool(9L,"再次分配"));
        assertThrows(com.crm.common.BusinessException.class,()->service.assign(9L,11L));
        verify(mapper,never()).updatePool(any());
        assertEquals(0,lead.getInPool());assertEquals(10L,lead.getOwnerId());
    }
    @Test void listOmitsOtherOwners() {
        var mine=new Lead(); mine.setId(1L);mine.setOwnerId(10L);
        var other=new Lead();other.setId(2L);other.setOwnerId(11L);
        when(mapper.findAll()).thenReturn(List.of(mine,other));
        when(access.canReadLead(10L)).thenReturn(true);
        assertEquals(List.of(mine),service.list(null,null,null));
    }
    @Test void detailChecksOwner() {
        var lead=new Lead();lead.setOwnerId(11L);
        when(mapper.findById(2L)).thenReturn(lead);
        doThrow(new com.crm.common.BusinessException("不能访问")).when(access).checkLead(11L);
        assertThrows(com.crm.common.BusinessException.class,()->service.detail(2L));
    }
    @Test void assignUsesEmployeeNameAndExitsPool() {
        when(access.canAssignPool()).thenReturn(true);
        when(access.operator()).thenReturn(true);
        var lead=new Lead();lead.setId(1L);lead.setInPool(1);
        when(mapper.findById(1L)).thenReturn(lead);
        when(employees.activeEmployeeName(10L)).thenReturn("销售甲");
        when(employees.findRolesByEmployeeId(10L)).thenReturn(List.of("销售人员"));
        when(employees.findRoleCodesByEmployeeId(10L)).thenReturn(List.of("ROLE_SALESPERSON"));
        service.assign(1L,10L);
        verify(access).requireOperator();
        assertEquals(10L,lead.getOwnerId());assertEquals("销售甲",lead.getOwnerName());
        assertEquals(0,lead.getInPool());
        verify(mapper).updatePool(lead);
    }
}
