package com.crm.pricing;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import com.crm.pricing.PricingModels.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc @Transactional
class PricingIntegrationTest {
 @Autowired org.springframework.test.web.servlet.MockMvc mvc; @Autowired JwtUtil jwt;
 @Autowired PricingService service; @Autowired JdbcTemplate db;
 Long admin,sales,other,customer,p1,p2;
 BigDecimal bd(String s){return new BigDecimal(s);}
 Long employee(String role){String name=UUID.randomUUID().toString();db.update("INSERT INTO sys_employee(employee_no,username,password_hash,name,status,employment_status) VALUES(?,?,?, ?,1,1)",name,name,"unused",name);Long id=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no=?",Long.class,name);db.update("INSERT INTO sys_employee_role(employee_id,role_id) SELECT ?,id FROM sys_role WHERE code=?",id,role);return id;}
 void login(Long id){var u=new LoginUser();u.setEmployeeId(id);LoginContext.set(u);}
 Long product(String price){String name=UUID.randomUUID().toString();db.update("INSERT INTO crm_product(name,price,status,stock) VALUES(?,?,'在售',100)",name,price);return db.queryForObject("SELECT id FROM crm_product WHERE name=?",Long.class,name);}
 @BeforeEach void setup(){db.update("UPDATE crm_promotion SET enabled=0 WHERE benefit_code IS NOT NULL");admin=employee("ROLE_ADMIN");sales=employee("ROLE_SALESPERSON");other=employee("ROLE_SALESPERSON");login(admin);String name=UUID.randomUUID().toString();db.update("INSERT INTO crm_customer(name,owner_id,vip) VALUES(?,?,1)",name,sales);customer=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,name);p1=product("10.01");p2=product("20.03");}
 @AfterEach void cleanup(){LoginContext.clear();}
 Long promotion(String type){var p=new Promotion();p.setName(UUID.randomUUID().toString());p.setType(type);p.setAudience("VIP");p.setRate(bd("0.85"));p.setThresholdAmount(bd("20"));p.setReduction(bd("2"));p.setSpecialPrice(bd("8"));p.setStackable(true);if(type.equals("SPECIAL_PRICE"))p.setProductIds(List.of(p1));service.savePromotion(null,p);return service.promotions().stream().filter(x->x.getName().equals(p.getName())).findFirst().orElseThrow().getId();}
 OrderRequest request(List<Long> promotions){return new OrderRequest(customer,List.of(new Line(p1,3),new Line(p2,1)),List.of(),promotions,null,null);}
 Long id(Map<String,Object> m){return ((Number)m.get("id")).longValue();}
 @Test void discountAndFullReductionAllocateExactlyAndPersist(){Long discount=promotion("DISCOUNT"),full=promotion("FULL_REDUCTION");var q=service.quote(request(List.of(discount,full)));assertEquals(bd("40.56"),q.getPayableAmount());assertEquals(q.getPayableAmount(),q.getItems().stream().map(Item::getPayableAmount).reduce(bd("0.00"),BigDecimal::add));var saved=service.save(null,request(List.of(discount,full)));assertEquals(2,((List<?>)saved.get("items")).size());assertEquals(bd("40.56"),saved.get("payable_amount"));}
 @Test void specialsAndAudienceAndPeriodAreEnforced(){Long special=promotion("SPECIAL_PRICE");assertEquals(bd("44.03"),service.quote(request(List.of(special))).getPayableAmount());db.update("UPDATE crm_customer SET vip=0 WHERE id=?",customer);assertThrows(BusinessException.class,()->service.quote(request(List.of(special))));db.update("UPDATE crm_customer SET vip=1 WHERE id=?",customer);var p=service.promotions().stream().filter(x->x.getId().equals(special)).findFirst().orElseThrow();p.setEndsAt(LocalDateTime.now().minusDays(1));service.savePromotion(special,p);assertThrows(BusinessException.class,()->service.quote(request(List.of(special))));}
 @Test void bundleExpandsAndCannotReceiveDoubleDiscount(){var b=new Bundle();b.setName(UUID.randomUUID().toString());b.setPrice(bd("25.00"));b.setItems(List.of(new Line(p1,1),new Line(p2,1)));service.saveBundle(null,b);Long bid=service.bundles().stream().filter(x->x.getName().equals(b.getName())).findFirst().orElseThrow().getId();var r=new OrderRequest(customer,List.of(),List.of(new BundleLine(bid,2)),List.of(),null,null);assertEquals(bd("50.00"),service.quote(r).getPayableAmount());Long discount=promotion("DISCOUNT");assertThrows(BusinessException.class,()->service.quote(new OrderRequest(customer,List.of(),r.bundles(),List.of(discount),null,null)));Long oid=id(service.save(null,r));service.confirm(oid);assertEquals(2,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,p1));}
 @Test void confirmationLocksPriceAndCancelRestoresInventoryOnce(){Long oid=id(service.save(null,request(List.of())));service.confirm(oid);assertEquals(3,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,p1));assertThrows(BusinessException.class,()->service.confirm(oid));db.update("UPDATE crm_product SET price=999 WHERE id=?",p1);service.adjust(oid,bd("40.00"),"长期采购优惠");assertEquals(bd("50.06"),service.detail(oid).get("original_amount"));assertEquals(3,((List<?>)service.detail(oid).get("logs")).size());assertThrows(BusinessException.class,()->service.save(oid,request(List.of())));service.cancel(oid);assertEquals(100,db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,p1));assertThrows(BusinessException.class,()->service.cancel(oid));}
 @Test void insufficientStockRollsBackEntireConfirmation(){Long oid=id(service.save(null,request(List.of())));db.update("UPDATE crm_product SET stock=0 WHERE id=?",p2);assertThrows(BusinessException.class,()->service.confirm(oid));assertEquals(100,db.queryForObject("SELECT stock FROM crm_product WHERE id=?",Integer.class,p1));assertEquals("草稿",service.detail(oid).get("status"));}
 @Test void modifiedRulesRequireResaveButHistorySurvivesDeletion(){Long discount=promotion("DISCOUNT");Long oid=id(service.save(null,request(List.of(discount))));var p=service.promotions().stream().filter(x->x.getId().equals(discount)).findFirst().orElseThrow();p.setRate(bd("0.9"));service.savePromotion(discount,p);assertThrows(BusinessException.class,()->service.confirm(oid));service.save(oid,request(List.of(discount)));service.confirm(oid);service.deletePromotion(discount);assertEquals(bd("45.06"),service.detail(oid).get("payable_amount"));assertEquals(3,((List<?>)service.detail(oid).get("logs")).size());}
 @Test void salesOnlyOwnCustomerAndCannotConfigureOrOverride(){login(sales);Long oid=id(service.save(null,request(List.of())));assertThrows(BusinessException.class,()->service.vip(customer,false));assertThrows(BusinessException.class,()->service.adjust(oid,bd("1"),"越权改价"));assertThrows(BusinessException.class,()->service.quote(new OrderRequest(customer,request(List.of()).items(),List.of(),List.of(),bd("1"),"越权")));login(other);assertThrows(BusinessException.class,()->service.detail(oid));assertThrows(BusinessException.class,()->service.save(null,request(List.of())));assertTrue(service.orders().stream().noneMatch(o->id(o).equals(oid)));}
 @Test void draftManualAdjustmentStillConfirms(){Long d=promotion("DISCOUNT");Long oid=id(service.save(null,request(List.of(d))));service.adjust(oid,bd("45.00"),"客户协商价格");service.confirm(oid);assertEquals(bd("45.00"),service.detail(oid).get("payable_amount"));}
 @Test void browserEndpointsUseCurrentUserAndPersistOrder() throws Exception {
  String adminToken="Bearer "+jwt.generate(admin,"pricing-admin","管理员");
  String body=service.encode(request(List.of()));
  var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/sales-orders").header("Authorization",adminToken).contentType("application/json").content(body))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(200)).andReturn();
  var json=new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getResponse().getContentAsString());Long oid=json.path("data").path("id").asLong();
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/sales-orders/"+oid).header("Authorization",adminToken)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items.length()").value(2));
  String salesToken="Bearer "+jwt.generate(sales,"pricing-sales","销售");
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/pricing/products").header("Authorization",salesToken)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/pricing/customers/"+customer+"/vip").header("Authorization",salesToken).contentType("application/json").content("{\"vip\":false}")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value(400));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/sales-orders")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
 }
 @Test void availableOffersConsiderCustomerAndCurrentDiscountedThreshold() {
  Long discount=promotion("DISCOUNT"),full=promotion("FULL_REDUCTION");
  var p=service.promotions().stream().filter(x->x.getId().equals(full)).findFirst().orElseThrow();p.setThresholdAmount(bd("45"));service.savePromotion(full,p);
  var result=service.options(request(List.of(discount)));
  var options=(List<Map<String,Object>>)result.get("promotions");
  var blocked=options.stream().filter(o->((Promotion)o.get("promotion")).getId().equals(full)).findFirst().orElseThrow();
  assertEquals(false,blocked.get("applicable"));assertTrue(blocked.get("reason").toString().contains("门槛"));
  db.update("UPDATE crm_customer SET vip=0 WHERE id=?",customer);
  options=(List<Map<String,Object>>)service.options(request(List.of())).get("promotions");
  assertFalse(options.stream().filter(o->((Promotion)o.get("promotion")).getId().equals(discount)).findFirst().orElseThrow().get("applicable").equals(true));
 }
 @Test void confirmedAdjustmentPreviewIsReadOnlyAndKeepsEveryDiscount() {
  Long discount=promotion("DISCOUNT");Long oid=id(service.save(null,request(List.of(discount))));service.confirm(oid);
  int logs=((List<?>)service.detail(oid).get("logs")).size();
  db.update("UPDATE crm_product SET price=999 WHERE id=?",p1);
  var preview=service.previewAdjustment(oid,bd("40.00"),"年度客户优惠");
  assertEquals(bd("50.06"),preview.getOriginalAmount());assertEquals(3,preview.getDiscounts().size());
  assertEquals(bd("42.56"),service.detail(oid).get("payable_amount"));assertEquals(logs,((List<?>)service.detail(oid).get("logs")).size());
  service.adjust(oid,bd("40.00"),"年度客户优惠");service.adjust(oid,bd("41.00"),"调整优惠额度");
  var latest=service.previewAdjustment(oid,bd("39.00"),"追加优惠");
  assertEquals(5,latest.getDiscounts().size());
  assertEquals(latest.getDiscountAmount(),latest.getDiscounts().stream().map(d->new BigDecimal(d.get("amount").toString())).reduce(bd("0.00"),BigDecimal::add));
  assertEquals(3,db.queryForObject("SELECT reserved_stock FROM crm_product WHERE id=?",Integer.class,p1));
  login(sales);assertThrows(BusinessException.class,()->service.previewAdjustment(oid,bd("1.00"),"无权限"));
 }
 @Test void previewAndOfferEndpointsMatchBrowserPayload() throws Exception {
  Long oid=id(service.save(null,request(List.of())));String token="Bearer "+jwt.generate(admin,"admin","管理员");
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/sales-orders/options").header("Authorization",token).contentType("application/json").content(service.encode(request(List.of()))))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.customer.vip").value(1));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/sales-orders/"+oid+"/adjust/preview").header("Authorization",token).contentType("application/json").content("{\"amount\":40,\"reason\":\"客户优惠\"}"))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.payableAmount").value(40));
  assertEquals(bd("50.06"),db.queryForObject("SELECT payable_amount FROM crm_sales_order WHERE id=?",BigDecimal.class,oid));
 }
 @Test void productScopedOfferCannotBeSelectedWithoutMatchingProduct() {
  Long special=promotion("SPECIAL_PRICE");
  var r=new OrderRequest(customer,List.of(new Line(p2,1)),List.of(),List.of(),null,null);
  var options=(List<Map<String,Object>>)service.options(r).get("promotions");
  assertEquals(false,options.stream().filter(o->((Promotion)o.get("promotion")).getId().equals(special)).findFirst().orElseThrow().get("applicable"));
  assertThrows(BusinessException.class,()->service.quote(new OrderRequest(customer,r.items(),List.of(),List.of(special),null,null)));
 }
 void enableVipBenefits(){db.update("UPDATE crm_promotion SET enabled=1,starts_at=NULL,ends_at=NULL WHERE benefit_code IS NOT NULL");}
 @Test void vipBenefitsApplyAutomaticallyAndChooseHighestTier() {
  enableVipBenefits();Long p=product("100");
  var r=new OrderRequest(customer,List.of(new Line(p,40)),List.of(),List.of(),null,null);
  var q=service.quote(r);assertEquals(bd("3700.00"),q.getPayableAmount());assertEquals(2,q.getDiscounts().size());
  assertEquals(bd("2850.00"),service.quote(new OrderRequest(customer,List.of(new Line(p,30)),List.of(),List.of(),null,null)).getPayableAmount());
  assertEquals(bd("5500.00"),service.quote(new OrderRequest(customer,List.of(new Line(p,60)),List.of(),List.of(),null,null)).getPayableAmount());
  Long oid=id(service.save(null,r));service.confirm(oid);db.update("UPDATE crm_customer SET vip=0 WHERE id=?",customer);
  assertEquals(bd("4000.00"),service.quote(r).getPayableAmount());assertEquals(bd("3700.00"),service.detail(oid).get("payable_amount"));
 }
 @Test void vipAutomaticallyChoosesSpecialPriceWithoutMultiplyingDiscounts() {
  enableVipBenefits();Long p=product("100");var special=new Promotion();special.setName(UUID.randomUUID().toString());special.setType("SPECIAL_PRICE");special.setAudience("CUSTOMERS");special.setCustomerIds(List.of(customer));special.setProductIds(List.of(p));special.setSpecialPrice(bd("90"));service.savePromotion(null,special);
  var r=new OrderRequest(customer,List.of(new Line(p,40)),List.of(),List.of(),null,null);
  assertEquals(bd("3500.00"),service.quote(r).getPayableAmount());
  db.update("UPDATE crm_promotion SET special_price=98 WHERE name=?",special.getName());
  assertEquals(bd("3700.00"),service.quote(r).getPayableAmount());
 }
 @Test void vipBundleDoesNotReceiveDailyDiscountButCountsForFullReduction() {
  enableVipBenefits();Long p=product("100");var b=new Bundle();b.setName(UUID.randomUUID().toString());b.setPrice(bd("3200"));b.setItems(List.of(new Line(p,40)));service.saveBundle(null,b);
  Long bid=service.bundles().stream().filter(x->x.getName().equals(b.getName())).findFirst().orElseThrow().getId();
  var q=service.quote(new OrderRequest(customer,List.of(),List.of(new BundleLine(bid,1)),List.of(),null,null));
  assertEquals(bd("3100.00"),q.getPayableAmount());assertEquals(2,q.getDiscounts().size());assertTrue(q.getDiscounts().stream().noneMatch(d->d.get("type").equals("DISCOUNT")));
 }
 @Test void vipFixedBenefitsCanBeDisabledButNotDeletedOrTurnedIntoOrdinaryOffers() {
  enableVipBenefits();var p=service.vipBenefits().stream().filter(x->x.getBenefitCode().equals("VIP_DAILY")).findFirst().orElseThrow();
  assertThrows(BusinessException.class,()->service.deletePromotion(p.getId()));p.setAudience("ALL");assertThrows(BusinessException.class,()->service.savePromotion(p.getId(),p));
  p.setAudience("VIP");p.setEnabled(false);service.savePromotion(p.getId(),p);
  assertEquals(bd("50.06"),service.quote(request(List.of())).getPayableAmount());
 }
}

