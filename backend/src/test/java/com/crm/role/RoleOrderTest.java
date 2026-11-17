package com.crm.role;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
class RoleOrderTest {
 RoleMapper db=mock(RoleMapper.class);AuthMapper auth=mock(AuthMapper.class);RoleService service=new RoleService(db,auth);
 @BeforeEach void setup(){var user=new LoginUser();user.setEmployeeId(1L);LoginContext.set(user);when(auth.isSuperAdmin(1L)).thenReturn(1);when(db.lockRoles()).thenReturn(List.of(1L,2L));}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void savesAllPositions(){service.reorder(List.of(2L,1L));verify(db).saveDisplayOrder(2L,0);verify(db).saveDisplayOrder(1L,1);}
 @Test void rejectsDuplicateOrStaleList(){assertThrows(BusinessException.class,()->service.reorder(List.of(1L,1L)));assertThrows(BusinessException.class,()->service.reorder(List.of(1L)));verify(db,never()).saveDisplayOrder(any(),anyInt());}
 @Test void adminOnly(){when(auth.isSuperAdmin(1L)).thenReturn(0);assertThrows(BusinessException.class,()->service.reorder(List.of(2L,1L)));verify(db,never()).lockRoles();}
}
