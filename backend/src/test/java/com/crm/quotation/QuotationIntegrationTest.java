package com.crm.quotation;
import com.crm.auth.*;
import com.crm.pricing.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.*;
import java.math.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @Transactional
class QuotationIntegrationTest {
 @Autowired QuotationService service; @Autowired PricingService pricing; @Autowired JdbcTemplate db; @Autowired MockMvc mvc; @Autowired JwtUtil jwt;
 Long admin,sales,other,warehouse,customer,product,currentQuote;
 Long employee(String role){String key=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name) VALUES(?,?,'test',?)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 @BeforeEach void setup(){admin=employee("ROLE_ADMIN");sales=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");warehouse=employee("ROLE_WAREHOUSE");String key=UUID.randomUUID().toString();db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",key,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,key);db.update("INSERT INTO crm_product(name,price,stock,status,spec,unit) VALUES(?,10,100,'在售','60×90cm','条')",key);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,key);login(sales);}
 @AfterEach void clear(){LoginContext.clear();}
 QuotationService.Request request(String price,int revision){return new QuotationService.Request(customer,"民宿浴巾采购报价",LocalDate.now(),LocalDate.now().plusDays(3),List.of(new QuotationService.Line(product,10,new BigDecimal(price))),"客户长期采购协商价","交付前确认数量",revision);}
 Long create(String price){currentQuote=((Number)service.save(null,request(price,0)).get("id")).longValue();return currentQuote;}
 QuotationService.Action action(){return new QuotationService.Action(1,"核对采购安排",round(currentQuote));}
 void approve(Long id){var q=service.submit(id,action());while("待审批".equals(q.get("status"))){var steps=(List<Map<String,Object>>)q.get("steps");int step=((Number)q.get("current_step")).intValue();login(((Number)steps.get(step-1).get("approverId")).longValue());q=service.review(id,new QuotationService.Decision(1,step,true,"核对利润及价格，同意",round(currentQuote)));}login(sales);}
 @Test void standardQuotePublishesAndConvertsExactlyOnceWithoutReservingStock(){Long id=create("10.00");assertEquals("待审批",service.submit(id,action()).get("status"));service.withdraw(id,action());approve(id);service.customerDecision(id,new QuotationService.CustomerDecision(1,true,"客户电话确认采购",round(currentQuote)));Long order=service.convert(id,action());assertEquals(order,service.convert(id,action()));assertEquals("草稿",db.queryForObject("SELECT status FROM crm_sales_order WHERE id=?",String.class,order));assertEquals(0,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,product));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_customer_price_history WHERE order_id=?",Integer.class,order));pricing.confirm(order);assertEquals(10,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,product));assertEquals(100,db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,product));}
 @Test void specialQuoteRequiresIndependentApprovalThenRetainsPerItemPrice(){Long id=create("8.00");var q=service.submit(id,action());assertEquals("待审批",q.get("status"));assertThrows(BusinessException.class,()->service.review(id,new QuotationService.Decision(1,1,true,"自己审批",round(currentQuote))));assertThrows(BusinessException.class,()->service.customerDecision(id,new QuotationService.CustomerDecision(1,true,"提前接受",round(currentQuote))));var nodes=(List<Map<String,Object>>)q.get("steps");login(((Number)nodes.get(0).get("approverId")).longValue());service.review(id,new QuotationService.Decision(1,1,true,"同意协议价",round(currentQuote)));login(sales);service.customerDecision(id,new QuotationService.CustomerDecision(1,true,"客户邮件确认价格",round(currentQuote)));Long order=service.convert(id,action());assertEquals(new BigDecimal("8.0000"),db.queryForObject("SELECT deal_price FROM crm_order_item WHERE order_id=?",BigDecimal.class,order));pricing.confirm(order);assertEquals(new BigDecimal("80.00"),db.queryForObject("SELECT payable_amount FROM crm_sales_order WHERE id=?",BigDecimal.class,order));}
 @Test void productChangePreventsSilentRepricingAndLeavesNoOrder(){Long id=create("10.00");approve(id);service.customerDecision(id,new QuotationService.CustomerDecision(1,true,"客户确认",round(currentQuote)));db.update("UPDATE crm_product SET price=12 WHERE id=?",product);assertThrows(BusinessException.class,()->service.convert(id,action()));assertNull(db.queryForObject("SELECT order_id FROM crm_quotation WHERE id=?",Long.class,id));assertEquals(new BigDecimal("100.00"),service.detail(id).get("amount"));}
 @Test void expirationBlocksSubmitAcceptReviewAndConversion(){Long id=create("8.00");var q=service.submit(id,action());var nodes=(List<Map<String,Object>>)q.get("steps");db.update("UPDATE crm_quotation SET valid_until=DATE_SUB(CURRENT_DATE,INTERVAL 1 DAY) WHERE id=?",id);login(((Number)nodes.get(0).get("approverId")).longValue());assertFalse((Boolean)service.detail(id).get("canReview"));assertThrows(BusinessException.class,()->service.review(id,new QuotationService.Decision(1,1,true,"过期审批",round(currentQuote))));login(sales);assertThrows(BusinessException.class,()->service.customerDecision(id,new QuotationService.CustomerDecision(1,true,"过期接受",round(currentQuote))));assertThrows(BusinessException.class,()->service.convert(id,action()));}
 @Test void revisionRequiresResubmissionAndArchivesPreviousSnapshot(){Long id=create("10.00");approve(id);var q=service.save(id,request("9.00",1));assertEquals(2,((Number)q.get("revision")).intValue());assertEquals("草稿",q.get("status"));assertThrows(BusinessException.class,()->service.submit(id,action()));assertTrue(((List<Map<String,Object>>)q.get("events")).stream().anyMatch(e->e.get("action").equals("修订前归档")));}
 @Test void customerRejectionAndPendingApprovalCannotConvert(){Long id=create("10.00");approve(id);service.customerDecision(id,new QuotationService.CustomerDecision(1,false,"客户暂缓采购",round(currentQuote)));assertThrows(BusinessException.class,()->service.convert(id,action()));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_order_reservation WHERE order_id=(SELECT order_id FROM crm_quotation WHERE id=?)",Integer.class,id));}
 @Test void crossOwnerAndOperationalRolesCannotReadOrMutateQuotes()throws Exception{Long id=create("10.00");login(other);assertThrows(BusinessException.class,()->service.detail(id));assertThrows(BusinessException.class,()->service.save(id,request("9.00",1)));mvc.perform(get("/api/quotations").header("Authorization","Bearer "+jwt.generate(warehouse,"warehouse","仓储"))).andExpect(status().isForbidden());}
 @Test void directOrderCannotForgeQuotationAuthorization(){Long id=create("10.00");assertThrows(BusinessException.class,()->pricing.save(null,new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,10)),List.of(),List.of(),null,null,null,LocalDate.now(),id)));}
 @Test void withdrawnApprovalCanBeEditedAndCannotBeReviewedAsOldVersion(){Long id=create("8.00");var q=service.submit(id,action());var first=((List<Map<String,Object>>)q.get("steps")).get(0);service.withdraw(id,action());service.save(id,request("7.00",1));login(((Number)first.get("approverId")).longValue());assertThrows(BusinessException.class,()->service.review(id,new QuotationService.Decision(1,1,true,"处理旧版本",round(currentQuote))));}
 @Test void approvedQuoteCanPrintDataWithoutChangingHistoricalCustomerPrices()throws Exception{Long id=create("10.00");approve(id);mvc.perform(get("/api/quotations/"+id).header("Authorization","Bearer "+jwt.generate(sales,"sales","销售"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.snapshot.quote.items[0].quantity").value(10)).andExpect(jsonPath("$.data.snapshot.quote.items[0].dealPrice").value(10));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_customer_price_history WHERE customer_id=?",Integer.class,customer));}

 Long assigned(Map<String,Object> q){return ((Number)((List<Map<String,Object>>)q.get("steps")).get(((Number)q.get("current_step")).intValue()-1).get("approverId")).longValue();}
 @Test void transferUpdatesAuthorityAndKeepsCurrentNodeAndEvidence(){
  Long qid=create("8.00");var q=service.submit(qid,action());Long old=assigned(q),target=employee("ROLE_ADMIN");login(old);
  assertTrue((Boolean)service.detail(qid).get("canTransfer"));assertTrue(service.transferOptions(qid).stream().anyMatch(e->((Number)e.get("id")).longValue()==target));
  q=service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"原审批人出差，转交处理",round(currentQuote)));assertEquals(target,assigned(q));assertEquals("待审批",q.get("status"));assertEquals(1,((Number)q.get("current_step")).intValue());
  assertFalse((Boolean)q.get("canReview"));assertThrows(BusinessException.class,()->service.review(qid,new QuotationService.Decision(1,1,true,"旧审批人不可处理",round(currentQuote))));
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,admin,"重复转交",round(currentQuote))));
  assertTrue(((List<Map<String,Object>>)q.get("events")).stream().anyMatch(e->"转交审批".equals(e.get("action"))&&e.get("note").toString().contains("出差")));
  login(target);assertTrue((Boolean)service.detail(qid).get("canReview"));assertEquals("已批准",service.review(qid,new QuotationService.Decision(1,1,true,"接收后核对通过",round(currentQuote))).get("status"));
 }
 @Test void administratorRecoversDisabledApproverButCannotWeakenCandidateRules(){
  Long qid=create("8.00");var q=service.submit(qid,action());Long old=assigned(q),target=employee("ROLE_ADMIN");db.update("UPDATE sys_employee SET status=0 WHERE id=?",old);login(admin);
  assertTrue((Boolean)service.detail(qid).get("canTransfer"));
  for(Long invalid:List.of(sales,other,warehouse,old))assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,invalid,"不能转给不符合条件人员",round(currentQuote))));
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(2,1,old,target,"错误版本",round(currentQuote))));
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,2,old,target,"错误节点",round(currentQuote))));
  service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"原审批人停用，恢复流程",round(currentQuote)));login(target);assertTrue((Boolean)service.detail(qid).get("canReview"));
 }
 @Test void applicantCannotTransferAndExpiredOrCompletedFlowCannotTransfer() throws Exception{
  Long qid=create("8.00");var q=service.submit(qid,action());Long old=assigned(q),target=employee("ROLE_ADMIN");
  assertThrows(BusinessException.class,()->service.transferOptions(qid));assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"申请人试图转交",round(currentQuote))));
  mvc.perform(get("/api/quotations/"+qid+"/transfer-options").header("Authorization","Bearer "+jwt.generate(warehouse,"warehouse","仓储"))).andExpect(status().isForbidden());
  login(admin);db.update("UPDATE crm_quotation SET valid_until=DATE_SUB(CURRENT_DATE,INTERVAL 1 DAY) WHERE id=?",qid);
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"过期不能转交",round(currentQuote))));
  db.update("UPDATE crm_quotation SET valid_until=DATE_ADD(CURRENT_DATE,INTERVAL 3 DAY),status='已批准' WHERE id=?",qid);
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"已完成不能转交",round(currentQuote))));
 }
 @Test void transferCannotUseFutureStageApproverAndRejectsStaleAssignment(){
  db.update("UPDATE crm_approval_rule SET stages=JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','DIRECTOR','minAmount',0)) WHERE business_type='QUOTATION'");
  Long qid=create("8.00");var q=service.submit(qid,action());Long old=assigned(q),future=((Number)((List<Map<String,Object>>)q.get("steps")).get(1).get("approverId")).longValue(),target=employee("ROLE_ADMIN");login(admin);
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,future,"不能重复占用审批节点",round(currentQuote))));
  service.transfer(qid,new QuotationService.Transfer(1,1,old,target,"转交当前节点",round(currentQuote)));
  assertThrows(BusinessException.class,()->service.transfer(qid,new QuotationService.Transfer(1,1,old,admin,"旧页面不能覆盖新指派",round(currentQuote))));
 }

 @Test void quotePagesFilterBeforeLimitAndClampAfterDeletion(){
  String key="PAGE-"+UUID.randomUUID();for(int i=0;i<17;i++){Long qid=create("10.00");db.update("UPDATE crm_quotation SET name=? WHERE id=?",key+"-"+i,qid);}
  var first=service.page(1,10,key,"草稿","");var second=service.page(2,10,key,"草稿","");assertEquals(17L,first.get("total"));assertEquals(10,((List<?>)first.get("items")).size());assertEquals(7,((List<?>)second.get("items")).size());
  var ids=new HashSet<Long>();for(var row:(List<Map<String,Object>>)first.get("items"))ids.add(((Number)row.get("id")).longValue());for(var row:(List<Map<String,Object>>)second.get("items"))assertTrue(ids.add(((Number)row.get("id")).longValue()));
  assertEquals(2,service.page(99,10,key,"","").get("page"));assertEquals(0L,service.page(1,10,key,"已批准","").get("total"));
  login(other);assertEquals(0L,service.page(1,10,key,"","").get("total"));assertEquals(0,((List<?>)service.page(1,10,key,"","").get("items")).size());
 }
 @Test void quoteApprovalPagesFollowTransferAndReviewedTabs(){
  Long qid=create("8.00");String key="PAGE-"+UUID.randomUUID();db.update("UPDATE crm_quotation SET name=? WHERE id=?",key,qid);var q=service.submit(qid,action());Long original=assigned(q),target=employee("ROLE_ADMIN");
  assertEquals(1L,service.page(1,15,key,"","mine").get("total"));assertEquals(0L,service.page(1,15,key,"","todo").get("total"));
  login(original);assertEquals(1L,service.page(1,15,key,"","todo").get("total"));service.transfer(qid,new QuotationService.Transfer(1,1,original,target,"转交验证分页",round(currentQuote)));assertEquals(0L,service.page(1,15,key,"","todo").get("total"));
  login(target);assertEquals(1L,service.page(1,15,key,"","todo").get("total"),"recipient todo");service.review(qid,new QuotationService.Decision(1,1,true,"核对通过",round(currentQuote)));assertEquals(0L,service.page(1,15,key,"","todo").get("total"));assertEquals(1L,service.page(1,15,key,"","done").get("total"),"reviewed history");
 }
 @Test void quotePageCustomerScopeAndExpiryFiltersMatchDetail(){Long qid=create("10.00");String key="PAGE-"+UUID.randomUUID();db.update("UPDATE crm_quotation SET name=?,valid_until=DATE_SUB(CURRENT_DATE,INTERVAL 1 DAY) WHERE id=?",key,qid);assertEquals(1L,service.page(1,15,key,"已过期","").get("total"));assertEquals(0L,service.page(1,15,key,"草稿","").get("total"));db.update("UPDATE crm_customer SET owner_id=? WHERE id=?",other,customer);assertEquals(0L,service.page(1,15,key,"","").get("total"));}

 @Test void handledTabRetainsHistoricalApprovalsAcrossRevisionsAndWithdrawals(){
  Long qid=create("8.00");approve(qid);var q=service.detail(qid);Long reviewer=((Number)((List<Map<String,Object>>)q.get("steps")).get(0).get("reviewerId")).longValue();String key="HISTORY-"+UUID.randomUUID();db.update("UPDATE crm_quotation SET quotation_no=? WHERE id=?",key,qid);
  login(sales);service.save(qid,request("7.00",1));login(reviewer);assertEquals(1L,service.page(1,15,key,"","done").get("total"));assertEquals("草稿",((List<Map<String,Object>>)service.page(1,15,key,"","done").get("items")).get(0).get("status"));
  login(sales);service.submit(qid,new QuotationService.Action(2,"修订报价再次审核",round(currentQuote)));service.withdraw(qid,new QuotationService.Action(2,"撤回本轮申请",round(currentQuote)));login(reviewer);assertEquals(1L,service.page(1,15,key,"","done").get("total"));
  login(other);assertEquals(0L,service.page(1,15,key,"","done").get("total"));
 }
 @Test void rejectedQuoteRemainsHandledAfterEditingWithoutTreatingTransferAsReview(){
  Long qid=create("8.00");var q=service.submit(qid,action());Long original=assigned(q),target=employee("ROLE_ADMIN");String key="HISTORY-"+UUID.randomUUID();db.update("UPDATE crm_quotation SET quotation_no=? WHERE id=?",key,qid);login(original);service.transfer(qid,new QuotationService.Transfer(1,1,original,target,"交给独立审批人",round(currentQuote)));assertEquals(0L,service.page(1,15,key,"","done").get("total"));login(target);service.review(qid,new QuotationService.Decision(1,1,false,"需重新核价",round(currentQuote)));login(sales);service.save(qid,request("9.00",1));login(target);assertEquals(1L,service.page(1,15,key,"","done").get("total"));assertTrue(((List<Map<String,Object>>)service.detail(qid).get("events")).stream().anyMatch(e->"审批驳回".equals(e.get("action"))));
 }
 int round(Long qid){return db.queryForObject("SELECT approval_round FROM crm_quotation WHERE id=?",Integer.class,qid);}

 @Test void previousRoundCannotReviewTransferWithdrawOrSubmitAfterResubmission(){
  Long qid=create("8.00");var zero=new QuotationService.Action(1,"首次提交",0);var first=service.submit(qid,zero);assertEquals(1,round(qid));Long reviewer=assigned(first);var staleReview=new QuotationService.Decision(1,1,true,"旧轮次意见",1);var staleAction=new QuotationService.Action(1,"旧轮次请求",1);var staleTransfer=new QuotationService.Transfer(1,1,reviewer,admin,"旧轮次转交",1);
  service.withdraw(qid,staleAction);assertEquals(1,round(qid));service.submit(qid,new QuotationService.Action(1,"重新发起",1));assertEquals(2,round(qid));assertThrows(BusinessException.class,()->service.withdraw(qid,staleAction));assertThrows(BusinessException.class,()->service.submit(qid,staleAction));login(reviewer);assertThrows(BusinessException.class,()->service.review(qid,staleReview));assertThrows(BusinessException.class,()->service.transfer(qid,staleTransfer));assertEquals("待审批",service.detail(qid).get("status"));service.review(qid,new QuotationService.Decision(1,1,true,"核对本轮内容，同意",2));login(sales);assertThrows(BusinessException.class,()->service.customerDecision(qid,new QuotationService.CustomerDecision(1,true,"旧轮次客户接受",1)));service.customerDecision(qid,new QuotationService.CustomerDecision(1,true,"确认本轮客户接受",2));assertThrows(BusinessException.class,()->service.convert(qid,staleAction));Long converted=service.convert(qid,new QuotationService.Action(1,"按第二轮接受的报价转单",2));assertEquals(converted,service.convert(qid,new QuotationService.Action(1,"重复查询原订单",2)));
 }
 @Test void missingRoundIsRejectedAndRoundSurvivesContentRevision(){
  Long qid=create("8.00");assertThrows(BusinessException.class,()->service.submit(qid,new QuotationService.Action(1,"旧客户端未传轮次",null)));var q=service.submit(qid,new QuotationService.Action(1,"发起第一轮",0));Long reviewer=assigned(q);login(reviewer);assertThrows(BusinessException.class,()->service.review(qid,new QuotationService.Decision(1,1,true,"未传轮次",null)));service.review(qid,new QuotationService.Decision(1,1,false,"需修订",1));login(sales);service.save(qid,request("9.00",1));assertEquals(1,round(qid));service.submit(qid,new QuotationService.Action(2,"修订后发起第二轮",1));assertEquals(2,round(qid));
 }
}
