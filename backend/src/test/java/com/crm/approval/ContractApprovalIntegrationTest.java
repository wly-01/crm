package com.crm.approval;
import com.crm.auth.*;
import com.crm.order.*;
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
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class ContractApprovalIntegrationTest {
 @Autowired ContractApprovalService approvals;@Autowired OrderService contracts;@Autowired ContractOrderService links;@Autowired PricingService pricing;@Autowired ContractApprovalMapper mapper;@Autowired JdbcTemplate db;@Autowired MockMvc mvc;@Autowired JwtUtil jwt;
 Long department,sales,manager,other,customer,product,cid;
 String key(){return UUID.randomUUID().toString();}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 Long employee(String role,Long dept){String k=key();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,department_id,status,employment_status) VALUES(?,?,?,'test',?,1,1)",k,k,k,dept);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,k);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 @BeforeEach void setup(){String k=key();db.update("INSERT INTO sys_department(name,code) VALUES(?,?)",k,k);department=db.queryForObject("SELECT id FROM sys_department WHERE code=?",Long.class,k);sales=employee("ROLE_SALESPERSON",department);manager=employee("ROLE_SALES_MANAGER",department);other=employee("ROLE_SALESPERSON",null);employee("ROLE_SALES_DIRECTOR",null);db.update("UPDATE sys_department SET manager_id=? WHERE id=?",manager,department);db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",k,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,k);db.update("INSERT INTO crm_product(name,price,stock,status) VALUES(?,10,100,'在售')",k);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,k);db.update("UPDATE crm_approval_rule SET stages='[{\"role\":\"MANAGER\",\"minAmount\":0},{\"role\":\"DIRECTOR\",\"minAmount\":0}]' WHERE business_type='CONTRACT'");login(sales);cid=contracts.createContract(new ContractRequest(key(),customer,null,new BigDecimal("1000"),"执行中",null,null,null)).getId();}
 @AfterEach void clear(){LoginContext.clear();}
 Long submit(){return ((Number)approvals.submit(cid,"采购合同核实后申请审批").get("id")).longValue();}
 @SuppressWarnings("unchecked") List<Map<String,Object>> steps(Long aid){return (List<Map<String,Object>>)approvals.detail(aid).get("steps");}
 void pass(Long aid,int step){Long actor=((Number)steps(aid).get(step-1).get("approverId")).longValue();login(actor);approvals.review(aid,new ContractApprovalService.Decision(true,"核对合同同意",step));}
 void approved(){Long aid=submit();pass(aid,1);pass(aid,2);login(sales);}
 ContractRequest request(String amount,String status){var c=contracts.contractDetail(cid);return new ContractRequest(c.getNo(),customer,null,new BigDecimal(amount),status,c.getSignDate(),null,null);}
 @Test void newContractRequiresApprovalThenSignatureBeforeExecution(){assertEquals("未提交",approvals.state(cid));assertEquals("待签署",contracts.contractDetail(cid).getStatus());assertTrue(links.options(customer).isEmpty());approved();assertEquals("已通过",approvals.state(cid));assertThrows(BusinessException.class,()->approvals.requireExecutable(cid));contracts.updateContract(cid,request("1000","执行中"));assertDoesNotThrow(()->approvals.requireExecutable(cid));assertEquals(1,links.options(customer).size());}
 @Test void cannotSelfReviewSkipNodesOrRepeatDecisions(){Long aid=submit();assertThrows(BusinessException.class,()->approvals.review(aid,new ContractApprovalService.Decision(true,"自己审批",1)));login(manager);assertThrows(BusinessException.class,()->approvals.review(aid,new ContractApprovalService.Decision(true,"跳级",2)));pass(aid,1);assertEquals("审批中",approvals.detail(aid).get("status"));assertThrows(BusinessException.class,()->approvals.review(aid,new ContractApprovalService.Decision(true,"重复",1)));pass(aid,2);assertEquals("已通过",approvals.detail(aid).get("status"));}
 @Test void rejectionCanBeRevisedAndResubmittedWithHistory(){Long first=submit();login(manager);approvals.review(first,new ContractApprovalService.Decision(false,"补充合同内容",1));login(sales);contracts.updateContract(cid,request("1200","待签署"));Long second=submit();assertNotEquals(first,second);assertEquals(2,approvals.list("all",cid).size());assertEquals("已驳回",approvals.detail(first).get("status"));}
 @Test void duplicateSubmissionAndExecutingWithoutApprovalAreRejected(){submit();assertThrows(BusinessException.class,this::submit);assertThrows(BusinessException.class,()->contracts.updateContract(cid,request("1000","执行中")));}
 @Test void importantChangeInvalidatesApprovedVersion(){approved();contracts.updateContract(cid,request("1000","执行中"));contracts.updateContract(cid,request("1500","执行中"));assertEquals("未提交",approvals.state(cid));assertEquals("待签署",contracts.contractDetail(cid).getStatus());assertFalse(approvals.approved(cid));assertTrue(links.options(customer).isEmpty());}
 @Test void pendingEditInvalidatesOldApplication(){Long aid=submit();contracts.updateContract(cid,request("1500","待签署"));login(manager);assertEquals("已失效",approvals.detail(aid).get("status"));assertThrows(BusinessException.class,()->approvals.review(aid,new ContractApprovalService.Decision(true,"旧申请",1)));}
 @Test void permissionScopeIsPreserved(){Long aid=submit();login(other);assertThrows(BusinessException.class,()->approvals.submit(cid,"越权"));assertThrows(BusinessException.class,()->approvals.detail(aid));assertTrue(approvals.list("all",cid).isEmpty());}
 @Test void changingRulesDoesNotChangeSubmittedNodes(){Long aid=submit();db.update("UPDATE crm_approval_rule SET stages='[{\"role\":\"MANAGER\",\"minAmount\":0}]' WHERE business_type='CONTRACT'");pass(aid,1);assertEquals("审批中",approvals.detail(aid).get("status"));assertEquals(2,steps(aid).size());pass(aid,2);}
 @Test void cannotAssociateUnapprovedContractAndLegacyContractsRemainCompatible(){var req=new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,2)),List.of(),List.of(),null,null);Long order=((Number)pricing.save(null,req).get("id")).longValue();assertThrows(BusinessException.class,()->links.bind(order,cid,"未审核关联"));db.update("DELETE FROM crm_contract_approval_state WHERE contract_id=?",cid);assertDoesNotThrow(()->links.bind(order,cid,"历史合同沿用原流程"));}
 @Test void withdrawAndHistoryProtection(){Long aid=submit();approvals.withdraw(aid);assertEquals("已撤回",approvals.detail(aid).get("status"));assertEquals("未提交",approvals.state(cid));assertThrows(BusinessException.class,()->contracts.deleteContract(cid));}
 @Test void attachmentChangesRequireAnotherApproval(){approved();db.update("INSERT INTO crm_business_attachment(request_key,business_type,business_id,original_name,media_type,byte_size,sha256,uploaded_by,uploader_name) VALUES(?,'CONTRACT',?,'合同.pdf','application/pdf',10,?,?,?)",key(),cid,"a".repeat(64),sales,"销售");assertFalse(approvals.approved(cid));assertEquals("待重新审批",approvals.state(cid));assertThrows(BusinessException.class,()->approvals.requireExecutable(cid));assertNotNull(submit());}
 @Test void confirmationRechecksContractApprovalAfterImportantEdit(){approved();contracts.updateContract(cid,request("1000","执行中"));Long order=((Number)pricing.save(null,new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,2)),List.of(),List.of(),null,null,cid)).get("id")).longValue();contracts.updateContract(cid,request("1500","执行中"));assertThrows(BusinessException.class,()->pricing.confirm(order));assertEquals("草稿",db.queryForObject("SELECT status FROM crm_sales_order WHERE id=?",String.class,order));}
 @Test void httpSubmissionAndReviewUseCurrentActor()throws Exception{String token="Bearer "+jwt.generate(sales,"sales","销售");mvc.perform(post("/api/contracts/"+cid+"/approval").header("Authorization",token).contentType("application/json").content("{\"reason\":\"核对客户与金额\"}")).andExpect(status().isOk());mvc.perform(get("/api/contracts/"+cid+"/approvals").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));}
}
