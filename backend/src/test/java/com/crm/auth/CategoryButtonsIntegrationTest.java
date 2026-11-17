package com.crm.auth;
import com.crm.order.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @AutoConfigureMockMvc @Transactional
class CategoryButtonsIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JwtUtil jwt; @Autowired JdbcTemplate db;
 @Autowired ObjectMapper json; @Autowired OrderService service;
 @Test void buttonsPersistAndOnlyReorderSiblings() throws Exception {
  Long admin=db.queryForObject("SELECT id FROM sys_employee WHERE employee_no='admin'",Long.class);
  String token="Bearer "+jwt.generate(admin,"admin","管理员"),code="C"+UUID.randomUUID();
  var root=service.createCategory(new ProductCategoryRequest(code,code,0,"启用",null));
  var attrs=json.readTree("[{\"code\":\"size\",\"name\":\"尺寸\",\"type\":\"text\"}]");
  var body=new HashMap<String,Object>();body.put("name",code+"子");body.put("code",code+"S");body.put("parentCode",code);body.put("sortOrder",0);body.put("status","启用");body.put("attributes",attrs);
  var response=mvc.perform(post("/api/product-categories").header("Authorization",token).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andReturn();
  Long id=json.readTree(response.getResponse().getContentAsString()).path("data").path("id").asLong();
  assertEquals(code,service.categoryDetail(id).getParentCode());
  assertEquals(attrs,json.readTree(service.categoryDetail(id).getAttributes()));
  int topSort=service.categoryDetail(root.getId()).getSortOrder();
  body.put("name",code+"改");body.put("status","停用");
  mvc.perform(put("/api/product-categories/"+id).header("Authorization",token).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk());
  assertEquals(code+"改",service.categoryDetail(id).getName());
  assertEquals("停用",service.categoryDetail(id).getStatus());
  assertEquals(topSort,service.categoryDetail(root.getId()).getSortOrder());
  mvc.perform(delete("/api/product-categories/"+root.getId()).header("Authorization",token)).andExpect(status().isBadRequest());
  mvc.perform(delete("/api/product-categories/"+id).header("Authorization",token)).andExpect(status().isOk());
  assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM crm_product_category WHERE id=?",Integer.class,id));
  mvc.perform(delete("/api/product-categories/"+root.getId()).header("Authorization",token)).andExpect(status().isOk());
 }
}
