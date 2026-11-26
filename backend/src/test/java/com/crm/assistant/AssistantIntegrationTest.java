package com.crm.assistant;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.util.ReflectionTestUtils;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class AssistantIntegrationTest {
 @Autowired org.springframework.core.env.Environment environment;
 @Autowired AssistantService service;@Autowired JdbcTemplate db;@Autowired JwtUtil jwt;@Autowired MockMvc mvc;
 @Autowired AssistantCustomerService customerService;
 java.util.List<Long> testCustomers=new java.util.ArrayList<>();
 Long a,b;HttpServer agent;CountDownLatch release;ExecutorService pool;
 Long employee(){String k="ai-"+UUID.randomUUID();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status,employment_status) VALUES(?,?,?,'test',1,1)",k,k,k);return db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,k);}
 void login(Long id){var user=new LoginUser();user.setEmployeeId(id);LoginContext.set(user);}
 @BeforeEach void setup() throws Exception {
  a=employee();b=employee();login(a);
  ReflectionTestUtils.setField(service,"key","test-key-12345678901234567890123456789");
  agent=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);pool=Executors.newCachedThreadPool();agent.setExecutor(pool);
  agent.createContext("/run",exchange->{try{
   String body=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
   assertTrue(body.contains("per-request-token"));
   exchange.sendResponseHeaders(200,0);
   if(body.contains("wait-for-stop")){exchange.getResponseBody().write("{\"kind\":\"status\",\"name\":\"test\",\"status\":\"处理中\"}\n".getBytes(StandardCharsets.UTF_8));exchange.getResponseBody().flush();try{release.await(5,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
   String result="{\"kind\":\"result\",\"data\":{\"answer\":\"测试回答\",\"needs\":[],\"pending\":[],\"suggestedReply\":\"\"}}\n";
   exchange.getResponseBody().write(result.getBytes(StandardCharsets.UTF_8));
  }finally{exchange.close();}});agent.start();ReflectionTestUtils.setField(service,"url","http://127.0.0.1:"+agent.getAddress().getPort());
 }
 @AfterEach void cleanup() throws Exception {
  if(release!=null)release.countDown();agent.stop(0);pool.shutdownNow();
  // Wait for asynchronous writes before deleting fixtures.
  for(int i=0;i<100&&db.queryForObject("SELECT COUNT(*) FROM crm_ai_session WHERE employee_id IN (?,?) AND busy=1",Integer.class,a,b)>0;i++)Thread.sleep(30);
  db.update("DELETE e FROM crm_ai_event e JOIN crm_ai_turn t ON t.id=e.turn_id JOIN crm_ai_session s ON s.id=t.session_id WHERE s.employee_id IN (?,?)",a,b);
  db.update("DELETE t FROM crm_ai_turn t JOIN crm_ai_session s ON s.id=t.session_id WHERE s.employee_id IN (?,?)",a,b);
  db.update("DELETE FROM crm_ai_session WHERE employee_id IN (?,?)",a,b);for(Long c:testCustomers){db.update("DELETE FROM crm_follow WHERE customer_id=?",c);db.update("DELETE FROM crm_contact WHERE customer_id=?",c);db.update("DELETE FROM crm_customer WHERE id=?",c);}
  db.update("DELETE FROM sys_employee_role WHERE employee_id IN (?,?)",a,b);db.update("DELETE FROM sys_employee WHERE id IN (?,?)",a,b);LoginContext.clear();
 }
 Long session(){return ((Number)((Map<?,?>)service.create()).get("id")).longValue();}
 void awaitDone(Long sid) throws Exception {for(int i=0;i<150;i++){if(db.queryForObject("SELECT busy FROM crm_ai_session WHERE id=?",Integer.class,sid)==0)return;Thread.sleep(30);}fail("assistant did not finish");}
 @Test void localAgentConfigurationIsImportedWithoutSpecialLauncher(){
  org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.exists(java.nio.file.Path.of("backend/assistant-local.properties")));
  assertTrue(environment.getProperty("crm.agent.key", "").length()>=32,"Local internal key must be loaded without printing it");
  assertTrue(environment.getProperty("crm.agent.url", "").startsWith("http://127.0.0.1:"));
 }
 void salesRole(Long id){db.update("INSERT IGNORE INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_SALESPERSON'",id);}
 Long customer(Long owner){String name="AI客户-"+UUID.randomUUID();db.update("INSERT INTO crm_customer(name,owner_id,owner_name,in_pool) VALUES(?,?,?,0)",name,owner,"测试负责人");Long id=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,name);testCustomers.add(id);return id;}
 @Test void customerSearchAndBindingRespectCurrentOwnership(){salesRole(a);salesRole(b);Long own=customer(a),other=customer(b);var page=(Map<?,?>)customerService.search("AI客户-",1,20);var rows=(List<?>)page.get("items");assertTrue(rows.toString().contains(own.toString()));assertFalse(rows.toString().contains("id="+other+","));Long session=session();assertThrows(BusinessException.class,()->service.linkCustomer(session,other));service.linkCustomer(session,own);assertEquals(own,service.linkedCustomer(session));assertThrows(BusinessException.class,()->service.linkCustomer(session,own));login(b);assertThrows(BusinessException.class,()->service.linkedCustomer(session));}
 @Test void permissionLossBlocksPastContextAndMasksTitle(){salesRole(a);salesRole(b);Long cid=customer(a),sid=session();service.linkCustomer(sid,cid);service.rename(sid,"敏感客户讨论");db.update("UPDATE crm_customer SET owner_id=? WHERE id=?",b,cid);assertThrows(BusinessException.class,()->service.detail(sid));assertThrows(BusinessException.class,()->service.send(sid,new AssistantController.Message("查看跟进","blocked-key","question"),"Bearer per-request-token"));String list=service.list(1).toString();assertFalse(list.contains("敏感客户讨论"));assertTrue(list.contains("关联客户已不可访问"));service.archive(sid);}
 @Test void followsArePagedAndCustomerCannotChangeAfterConversation(){salesRole(a);Long cid=customer(a),sid=session();for(int i=0;i<12;i++)db.update("INSERT INTO crm_follow(customer_id,content,method,owner_id,owner_name) VALUES(?,?,'电话沟通',?,'测试人员')",cid,"沟通"+i,a);var first=(Map<?,?>)customerService.follows(cid,1,10);var second=(Map<?,?>)customerService.follows(cid,2,10);assertEquals(12L,first.get("total"));assertEquals(10,((List<?>)first.get("items")).size());assertEquals(2,((List<?>)second.get("items")).size());db.update("INSERT INTO crm_ai_turn(session_id,request_key,input_mode,user_text,status) VALUES(?,'existing-turn','question','之前的讨论','done')",sid);assertThrows(BusinessException.class,()->service.linkCustomer(sid,cid));assertThrows(BusinessException.class,()->customerService.search("",0,20));}
 @Test void priceHistoryKeepsOnlyReadableOrders(){salesRole(a);Long cid=customer(a);var mapper=org.mockito.Mockito.mock(com.crm.pricing.CustomerPriceMapper.class);org.mockito.Mockito.when(mapper.history(cid)).thenReturn(List.of(Map.of("id",1L,"owner_id",a,"product_name","可见成交"),Map.of("id",2L,"owner_id",b,"product_name","不可见成交")));var scope=org.springframework.test.util.ReflectionTestUtils.getField(customerService,"scope");var access=org.springframework.test.util.ReflectionTestUtils.getField(customerService,"access");var tested=new AssistantCustomerService(db,(BusinessAccess)access,(DataScope)scope,mapper);var result=(Map<?,?>)tested.prices(cid,1,10);assertEquals(1,result.get("total"));assertTrue(result.toString().contains("可见成交"));assertFalse(result.toString().contains("不可见成交"));}
 @Test void sessionsAreOwnedAndArchiveDoesNotDeleteHistory(){Long id=session();service.rename(id,"采购讨论");assertNotNull(service.detail(id));login(b);assertThrows(BusinessException.class,()->service.detail(id));assertThrows(BusinessException.class,()->service.rename(id,"越权"));assertThrows(BusinessException.class,()->service.stop(id));login(a);service.archive(id);assertNotNull(service.detail(id));assertThrows(BusinessException.class,()->service.rename(id,"归档后不能编辑"));assertEquals(1,db.queryForObject("SELECT archived FROM crm_ai_session WHERE id=?",Integer.class,id));}
 @Test void duplicateRequestsDoNotCreateTwoTurnsAndSummaryPersists() throws Exception {Long id=session();var m=new AssistantController.Message("查询产品","request-12345","question");service.send(id,m,"Bearer per-request-token");awaitDone(id);service.send(id,m,"Bearer per-request-token");assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM crm_ai_turn WHERE session_id=?",Integer.class,id));assertEquals("done",db.queryForObject("SELECT status FROM crm_ai_turn WHERE session_id=?",String.class,id));assertTrue(db.queryForObject("SELECT summary FROM crm_ai_session WHERE id=?",String.class,id).contains("测试回答"));assertFalse(db.queryForObject("SELECT summary FROM crm_ai_session WHERE id=?",String.class,id).contains("per-request-token"));}
 @Test void stopPreventsLateResultOverwritingNextTurn() throws Exception {Long id=session();release=new CountDownLatch(1);service.send(id,new AssistantController.Message("wait-for-stop","request-wait","question"),"Bearer per-request-token");for(int i=0;i<100&&db.queryForObject("SELECT COUNT(*) FROM crm_ai_event e JOIN crm_ai_turn t ON t.id=e.turn_id WHERE t.session_id=?",Integer.class,id)==0;i++)Thread.sleep(20);service.stop(id);service.send(id,new AssistantController.Message("new question","request-next","question"),"Bearer per-request-token");release.countDown();awaitDone(id);assertEquals("stopped",db.queryForObject("SELECT status FROM crm_ai_turn WHERE request_key='request-wait' AND session_id=?",String.class,id));assertEquals("done",db.queryForObject("SELECT status FROM crm_ai_turn WHERE request_key='request-next' AND session_id=?",String.class,id));}
 @Test void endpointRequiresAssistantPermissionAndValidInput() throws Exception {
  mvc.perform(get("/api/assistant/sessions")).andExpect(status().isUnauthorized());
  String no=db.queryForObject("SELECT employee_no FROM sys_employee WHERE id=?",String.class,a);String token=jwt.generate(a,no,"AI测试");
  mvc.perform(get("/api/assistant/sessions").header("Authorization","Bearer "+token)).andExpect(status().isForbidden());
  db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code='ROLE_ADMIN'",a);
  mvc.perform(get("/api/assistant/sessions").header("Authorization","Bearer "+token)).andExpect(status().isOk());
  login(a);Long id=session();mvc.perform(post("/api/assistant/sessions/"+id+"/messages").header("Authorization","Bearer "+token).contentType("application/json").content("{\"text\":\"\",\"requestKey\":\"invalid\",\"mode\":\"bad\"}")).andExpect(status().isBadRequest());
 }
}
