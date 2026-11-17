package com.crm.analytics;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalyticsServiceTest {
 AnalyticsMapper db;DataScope scope;BusinessAccess access;AnalyticsService service;LocalDate today=LocalDate.now();
 Map<String,Object> m(Object...p){return AnalyticsService.row(p);}
 @BeforeEach void setup(){db=mock(AnalyticsMapper.class);scope=mock(DataScope.class);access=mock(BusinessAccess.class);service=new AnalyticsService(db,scope,access);when(access.allowed(anyString(),eq("GET"))).thenReturn(true);when(scope.readCustomer(1L)).thenReturn(true);when(scope.readOrder(1L)).thenReturn(true);when(access.canReadLead(1L)).thenReturn(true);when(db.employees()).thenReturn(List.of(m("id",1L,"name","甲","employee_no","E1","department_id",10L),m("id",2L,"name","乙","employee_no","E2","department_id",20L)));when(db.departments()).thenReturn(List.of(m("id",10L,"name","一部"),m("id",20L,"name","二部")));when(db.customers()).thenReturn(List.of(m("id",11L,"name","甲客户","owner_id",1L,"created_at",today,"in_pool",0,"vip",1,"level","A"),m("id",22L,"name","乙客户","owner_id",2L,"created_at",today,"in_pool",0)));}
 Map<String,Object> report(String kind,Long dept,Long owner,String metric,String group,String value){return service.report(kind,today.withDayOfMonth(1),today,dept,owner,metric,group,value);}
 @SuppressWarnings("unchecked") List<Map<String,Object>> rows(Map<String,Object> r){return (List<Map<String,Object>>)r.get("rows");}
 @Test void unauthorizedOwnerAndDepartmentNeverExpandScope(){assertEquals(1,rows(report("customer",null,null,null,null,null)).size());assertTrue(rows(report("customer",null,2L,null,null,null)).isEmpty());assertTrue(rows(report("customer",20L,null,null,null,null)).isEmpty());assertEquals(1,((List<?>)((Map<?,?>)report("customer",null,null,null,null,null).get("filters")).get("owners")).size());}
 @Test void noCustomersMeansUndefinedCoverage(){var r=report("follow",20L,null,null,null,null);var metrics=(List<?>)r.get("metrics");assertEquals("",((Map<?,?>)metrics.get(2)).get("value"));assertTrue(rows(r).isEmpty());}
 @Test void legacyConvertedLeadDoesNotInventOrderAssociation(){when(db.leads()).thenReturn(List.of(m("id",31L,"name","采购线索","owner_id",1L,"created_at",today,"status","已转化","in_pool",0)));var r=rows(report("funnel",null,null,null,null,null)).get(0);assertTrue(((List<?>)r.get("keys")).contains("unlinked"));assertFalse(((List<?>)r.get("keys")).contains("order"));assertEquals("",r.get("convertedAt"));}
 @Test void funnelUsesSameCohortAndTracedCustomer(){when(db.leads()).thenReturn(List.of(m("id",31L,"name","采购线索","owner_id",1L,"created_at",today,"status","已转化","in_pool",0,"converted_at",today.atStartOfDay(),"converted_customer_id",11L),m("id",32L,"name","旧线索","owner_id",1L,"created_at",today.minusMonths(2),"status","新线索","in_pool",0)));when(db.orders()).thenReturn(List.of(m("id",40L,"customer_id",11L,"owner_id",1L,"status","已确认","created_at",today.atTime(10,0),"confirmed_at",today.atTime(11,0))));assertEquals(1,rows(report("funnel",null,null,"confirmed",null,null)).size());assertTrue(rows(report("funnel",null,null,null,"keys","unlinked")).isEmpty());}
 @Test void actualReceiptsUseReceiptDateNotOrderCohort(){when(db.orders()).thenReturn(List.of(m("id",40L,"order_no","SO40","customer_id",11L,"customer_name","甲客户","owner_id",1L,"status","已确认","confirmed_at",today.minusMonths(2))));when(db.receipts()).thenReturn(List.of(m("order_id",40L,"amount",80,"received_date",today),m("order_id",999L,"amount",99999,"received_date",today)));var r=rows(report("payment",null,null,null,null,null));assertEquals(1,r.size());assertEquals("实际回款",r.get(0).get("type"));assertEquals(80,r.get(0).get("received"));}
 @Test void invalidDatesAndMissingMenuRejected(){assertThrows(BusinessException.class,()->service.report("customer",today,today.plusDays(1),null,null,null,null,null));when(access.allowed("/api/analytics/customer","GET")).thenReturn(false);assertThrows(BusinessException.class,()->report("customer",null,null,null,null,null));}
 @Test void blankChartGroupExportsTheSameVisibleRows(){when(db.customers()).thenReturn(List.of(m("id",11L,"name","甲客户","owner_id",1L,"created_at",today,"in_pool",0)));assertEquals(1,rows(report("customer",null,null,null,"level","未填写")).size());}
 @Test void csvQuotesAndNeutralizesSpreadsheetFormula(){assertEquals("\"'=SUM(A1)\"",AnalyticsController.cell("=SUM(A1)"));assertEquals("\"a\"\"b,c\"",AnalyticsController.cell("a\"b,c"));}
}

@SpringBootTest @Transactional
class AnalyticsIntegrationTest {
 @Autowired AnalyticsService service;@Autowired JdbcTemplate db;
 @BeforeEach void login(){var u=new LoginUser();u.setEmployeeId(db.queryForObject("SELECT er.employee_id FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id WHERE r.code='ROLE_ADMIN' LIMIT 1",Long.class));LoginContext.set(u);}
 @AfterEach void clear(){LoginContext.clear();}
 @Test void allReportsExecuteAgainstActualSchema(){for(String kind:List.of("customer","follow","funnel","payment")){var r=service.report(kind,null,null,null,null,null,null,null);assertNotNull(r.get("metrics"));assertNotNull(r.get("rows"));}}
}
