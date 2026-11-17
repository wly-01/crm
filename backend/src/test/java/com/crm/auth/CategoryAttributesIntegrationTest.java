package com.crm.auth;
import com.crm.order.*;
import com.crm.common.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class CategoryAttributesIntegrationTest {
 @Autowired OrderService service;
 ObjectMapper json=new ObjectMapper();
 @Test void twoLevelsAndJsonSurviveUpdates() throws Exception {
  String code=UUID.randomUUID().toString();
  var root=service.createCategory(new ProductCategoryRequest(code,code,0,"启用",null));
  var template=json.readTree("[{\"code\":\"size\",\"name\":\"尺寸\",\"type\":\"integer\",\"required\":true}]");
  var child=service.createCategory(new ProductCategoryRequest(code+"子",code+"S",0,"启用",null,code,template));
  assertEquals(code,service.categoryDetail(child.getId()).getParentCode());
  assertEquals(template,json.readTree(child.getAttributes()));
  assertThrows(BusinessException.class,()->service.deleteCategory(root.getId()));
  assertThrows(BusinessException.class,()->service.createCategory(new ProductCategoryRequest("三级",code+"T",0,"启用",null,child.getCode(),template)));
  var values=json.readTree("{\"size\":0}");
  var product=service.createProduct(new ProductRequest(code,child.getName(),code,BigDecimal.ONE,"件","在售",10,"规格","品牌","材质","白","采购",1,"备注",values,json.readTree("[]")));
  assertEquals(values,json.readTree(product.getAttributes()));
  assertEquals("品牌",product.getBrand());
  service.updateProduct(product.getId(),new ProductRequest(code,child.getName(),code,BigDecimal.TEN,"件","在售",null));
  assertEquals(values,json.readTree(service.productDetail(product.getId()).getAttributes()));
  assertThrows(BusinessException.class,()->service.deleteCategory(child.getId()));
  assertThrows(BusinessException.class,()->service.createProduct(new ProductRequest(code,child.getName(),code+"bad",BigDecimal.ONE,"件","在售",10,null,null,null,null,null,null,null,json.readTree("{}"),null)));
 }
}
