package com.crm.order;

import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.pricing.*;
import com.crm.account.AccountService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class ContractOrderIntegrationTest {
    @Autowired JdbcTemplate db; @Autowired PricingService pricing; @Autowired OrderService catalog;
    @Autowired ContractOrderService links; @Autowired AccountService accounts; @Autowired JwtUtil jwt; @Autowired MockMvc mvc;
    Long sales,other,admin,finance,customer,product,contract;
    String key(){return UUID.randomUUID().toString();}
    void login(Long id){var user=new LoginUser();user.setEmployeeId(id);LoginContext.set(user);}
    Long employee(String role){String key=key();db.update("INSERT INTO sys_employee(employee_no,username,name,password_hash,status,employment_status) VALUES(?,?,?,'test',1,1)",key,key,key);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,key);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
    @BeforeEach void setup(){
        sales=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");admin=employee("ROLE_ADMIN");finance=employee("ROLE_FINANCE");
        String k=key();db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",k,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,k);
        db.update("INSERT INTO crm_product(name,price,stock,status) VALUES(?,10,100,'在售')",k);product=db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,k);
        login(sales);contract=contract(customer,"执行中",null);
    }
    @AfterEach void clear(){LoginContext.clear();}
    // These association fixtures represent historical contracts; approval enforcement has dedicated tests.
    Long contract(Long customer,String status,Long owner){Long id=catalog.createContract(new ContractRequest(key(),customer,null,new BigDecimal("1000"),status,"2026-11-01",owner,null)).getId();db.update("DELETE FROM crm_contract_approval_state WHERE contract_id=?",id);db.update("UPDATE crm_contract SET status=? WHERE id=?",status,id);return id;}
    PricingModels.OrderRequest request(Long cid){return new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,10)),List.of(),List.of(),null,null,cid);}
    Long order(Long cid){return ((Number)pricing.save(null,request(cid)).get("id")).longValue();}
    @SuppressWarnings("unchecked") Map<String,Object> summary(Long id){return (Map<String,Object>)links.overview(id).get("summary");}
    @Test void oneContractAcceptsMultipleOrdersAndConfirmedMoneyIsSummed(){
        Long first=order(contract),second=order(contract);
        assertEquals(2,summary(contract).get("orderCount"));assertEquals(0,summary(contract).get("confirmedCount"));
        pricing.confirm(first);pricing.confirm(second);
        assertEquals(2,summary(contract).get("confirmedCount"));assertEquals(0,new BigDecimal("200").compareTo((BigDecimal)summary(contract).get("net_amount")));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM crm_order_contract WHERE contract_id=?",Integer.class,contract));
        assertEquals(contract,((Number)pricing.detail(first).get("contract_id")).longValue());
    }
    @Test void replacingAndRemovingLinkKeepsOneRelationAndAuditWithoutChangingStock(){
        Long first=order(contract),next=contract(customer,"执行中",null);
        links.bind(first,next,"合同编号录入错误，核实后调整");
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM crm_order_contract WHERE order_id=?",Integer.class,first));
        assertEquals(next,db.queryForObject("SELECT contract_id FROM crm_order_contract WHERE order_id=?",Long.class,first));
        assertEquals(next,((PricingModels.OrderRequest)pricing.detail(first).get("request")).contractId());
        links.bind(first,null,"此单改为无合同采购");
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_order_contract WHERE order_id=?",Integer.class,first));
        assertNull(((PricingModels.OrderRequest)pricing.detail(first).get("request")).contractId());
        assertEquals(3,links.history(first).size());assertEquals(100,db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,product));
        assertEquals(new BigDecimal("100.00"),pricing.detail(first).get("payable_amount"));
    }
    @Test void crossCustomerContractIsRejectedWithoutChangingExistingRelation(){
        Long first=order(contract);String name=key();db.update("INSERT INTO crm_customer(name,owner_id) VALUES(?,?)",name,sales);Long otherCustomer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,name);
        Long wrong=contract(otherCustomer,"执行中",null);
        assertThrows(BusinessException.class,()->links.bind(first,wrong,"错误客户合同"));
        assertEquals(contract,db.queryForObject("SELECT contract_id FROM crm_order_contract WHERE order_id=?",Long.class,first));
    }
    @Test void anotherSalesCannotReadOrChangeTheAssociation(){
        Long first=order(contract);login(other);
        assertThrows(BusinessException.class,()->links.options(customer));assertThrows(BusinessException.class,()->links.overview(contract));
        assertThrows(BusinessException.class,()->links.bind(first,null,"越权解除"));assertThrows(BusinessException.class,()->pricing.detail(first));
    }
    @Test void finishedOrTerminatedContractsAreNotSelectableAndBlockConfirmation(){
        Long first=order(contract),stopped=contract(customer,"已终止",null);
        assertFalse(links.options(customer).stream().anyMatch(c->((Number)c.get("id")).longValue()==stopped));
        assertThrows(BusinessException.class,()->links.bind(first,stopped,"终止合同不能新增关联"));
        db.update("UPDATE crm_contract SET status='已完成' WHERE id=?",contract);
        assertThrows(BusinessException.class,()->pricing.confirm(first));
        assertEquals("草稿",db.queryForObject("SELECT status FROM crm_sales_order WHERE id=?",String.class,first));
    }
    @Test void associatedContractsCannotBeDeletedRenumberedOrAssignedAnotherCustomer(){
        order(contract);assertThrows(BusinessException.class,()->catalog.deleteContract(contract));
        var c=catalog.contractDetail(contract);
        assertThrows(BusinessException.class,()->catalog.updateContract(contract,new ContractRequest(key(),customer,null,c.getAmount(),c.getStatus(),c.getSignDate(),null,null)));
    }
    @Test void draftAndCancelledOrdersAreListedButExcludedFromMoney(){
        Long first=order(contract),cancelled=order(contract);order(contract);
        pricing.confirm(first);pricing.cancel(cancelled);
        assertEquals(3,summary(contract).get("orderCount"));assertEquals(1,summary(contract).get("confirmedCount"));
        assertEquals(0,new BigDecimal("100").compareTo((BigDecimal)summary(contract).get("net_amount")));
        assertThrows(BusinessException.class,()->links.bind(cancelled,null,"取消订单不能变更关联"));
    }
    @Test void receiptsAreAggregatedExactlyOnceAndFinanceCannotChangeLinks(){
        Long first=order(contract);pricing.confirm(first);login(finance);
        accounts.receive(first,new AccountService.Receipt(key(),new BigDecimal("40"),LocalDate.now(),"银行转账",key(),"已核实到账",null));
        assertEquals(0,new BigDecimal("40").compareTo((BigDecimal)summary(contract).get("received_amount")));
        assertEquals(0,new BigDecimal("60").compareTo((BigDecimal)summary(contract).get("outstanding_amount")));
        assertThrows(BusinessException.class,()->links.bind(first,null,"财务不可变更业务归属"));
    }
    @Test void confirmedHistoricalOrderCanBeLinkedAndPriceChangesKeepTheLink(){
        Long first=order(null);pricing.confirm(first);links.bind(first,contract,"补录历史订单所属合同");
        login(admin);pricing.adjust(first,new BigDecimal("90"),"核实原成交价格");
        assertEquals(contract,((Number)pricing.detail(first).get("contract_id")).longValue());
        assertEquals(contract,((PricingModels.OrderRequest)pricing.detail(first).get("request")).contractId());
    }
    @Test void orderWithoutContractRemainsCompatible(){
        Long first=order(null);pricing.confirm(first);
        assertNull(pricing.detail(first).get("contract_id"));assertEquals("已确认",pricing.detail(first).get("status"));
    }
    @Test void creationDefaultsDatesAndContractOwner(){
        var c=catalog.createContract(new ContractRequest(key(),customer,null,new BigDecimal("1000"),"待签署",null,null,null));
        assertEquals(LocalDate.now().toString(),c.getSignDate());assertEquals(sales,c.getOwnerId());
        assertEquals(db.queryForObject("SELECT name FROM sys_employee WHERE id=?",String.class,sales),c.getOwner());
        Long first=order(null);
        assertEquals(LocalDate.now(),((PricingModels.OrderRequest)pricing.detail(first).get("request")).orderDate());
    }
    @Test void explicitOrderDateSurvivesEditingAndPriceAdjustment(){
        LocalDate date=LocalDate.now().minusDays(3);
        var r=new PricingModels.OrderRequest(customer,List.of(new PricingModels.Line(product,10)),List.of(),List.of(),null,null,contract,date);
        Long first=((Number)pricing.save(null,r).get("id")).longValue();
        pricing.save(first,request(contract));
        assertEquals(date,((PricingModels.OrderRequest)pricing.detail(first).get("request")).orderDate());
        login(admin);pricing.adjust(first,new BigDecimal("90"),"核对价格");
        assertEquals(date,((PricingModels.OrderRequest)pricing.detail(first).get("request")).orderDate());
    }
    @Test void orderReadersDoNotGainAccessToAnotherSalesContract(){
        Long first=order(null);login(admin);Long restricted=contract(customer,"执行中",other);links.bind(first,restricted,"管理人员核实归属");login(sales);
        assertEquals(false,pricing.detail(first).get("contract_readable"));assertEquals("已关联（无合同查看权限）",pricing.detail(first).get("contract_no"));
        assertThrows(BusinessException.class,()->links.overview(restricted));
    }
    @Test void httpRoutesUseTheSameAssociationAndScope()throws Exception{
        Long first=order(null);String token="Bearer "+jwt.generate(sales,"sales","销售");
        mvc.perform(get("/api/sales-orders/contract-options").param("customerId",customer.toString()).header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data[?(@.id == "+contract+")]").isNotEmpty());
        mvc.perform(put("/api/sales-orders/"+first+"/contract").header("Authorization",token).contentType("application/json").content("{\"contractId\":"+contract+",\"reason\":\"核对合同后关联\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.data.contract_id").value(contract));
        mvc.perform(get("/api/contracts/"+contract+"/orders").header("Authorization",token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.summary.orderCount").value(1));
        mvc.perform(get("/api/contracts/"+contract+"/orders")).andExpect(status().isUnauthorized());
    }
}
