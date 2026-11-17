package com.crm.employee;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;

class PasswordResetTest {
 EmployeeMapper db; AuthMapper auth; EmployeeService service;
 @BeforeEach void setup(){db=mock(EmployeeMapper.class);auth=mock(AuthMapper.class);service=new EmployeeService(db,auth);var user=new LoginUser();user.setEmployeeId(1L);LoginContext.set(user);when(auth.isSuperAdmin(1L)).thenReturn(1);when(db.findById(2L)).thenReturn(new Employee());}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void savesHashAndAudit(){service.resetPassword(2L,"NewPass123","已核实员工身份");var hash=ArgumentCaptor.forClass(String.class);verify(db).updatePassword(eq(2L),hash.capture());assertNotEquals("NewPass123",hash.getValue());verify(db).recordPasswordReset(2L,1L,"已核实员工身份");}
 @Test void deniesNonAdmin(){when(auth.isSuperAdmin(1L)).thenReturn(0);assertThrows(BusinessException.class,()->service.resetPassword(2L,"NewPass123","已核实"));verify(db,never()).updatePassword(any(),any());}
 @Test void rejectsInvalidPasswordOrMissingReason(){assertThrows(BusinessException.class,()->service.resetPassword(2L,"123","已核实"));assertThrows(BusinessException.class,()->service.resetPassword(2L,"NewPass123"," "));verify(db,never()).updatePassword(any(),any());}
}
