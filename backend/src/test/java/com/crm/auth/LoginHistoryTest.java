package com.crm.auth;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.crm.common.BusinessException;
import org.springframework.mock.web.MockHttpServletRequest;
import java.util.List;
class LoginHistoryTest {
 LoginHistoryMapper db=mock(LoginHistoryMapper.class);AuthMapper auth=mock(AuthMapper.class);
 LoginHistoryService service=new LoginHistoryService(db,auth);
 @AfterEach void clear(){LoginContext.clear();}
 @Test void onlyCurrentEmployeeAndDatabasePagination(){var user=new LoginUser();user.setEmployeeId(7L);LoginContext.set(user);when(db.list(7L,10)).thenReturn(List.of());service.mine(2);verify(db).count(7L);verify(db).list(7L,10);assertThrows(BusinessException.class,()->service.mine(0));}
 @Test void recordsPeerNotUntrustedForwardedIp(){var request=new MockHttpServletRequest();request.setRemoteAddr("127.0.0.1");request.addHeader("X-Forwarded-For","1.2.3.4");request.addHeader("User-Agent","Firefox");service.record("unknown",request,"失败");verify(db).insert(null,"127.0.0.1","Firefox","失败");}
}
