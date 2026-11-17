package com.crm.auth;
import com.crm.role.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class MenuOrderIntegrationTest {
 @Autowired RoleMapper mapper;
 @Autowired RoleService service;
 @Test void movingMenuShiftsOnlySiblings() {
  var category=mapper.findAllPermissions().stream().filter(x->"product:category".equals(x.getCode())).findFirst().orElseThrow();
  var before=mapper.findSiblingIds(category.getParentId());
  var parent=mapper.findByIdNode(category.getParentId());
  service.updateMenu(category.getId(),new MenuUpdateRequest(category.getName(),category.getIcon(),0,1));
  var after=mapper.findSiblingIds(category.getParentId());
  assertEquals(category.getId(),after.get(0));
  for(int i=0;i<after.size();i++) assertEquals(i,mapper.findMenuSort(after.get(i)).getSortOrder());
  service.updateMenu(category.getId(),new MenuUpdateRequest(category.getName(),category.getIcon(),2,1));
  assertEquals(category.getId(),mapper.findSiblingIds(category.getParentId()).get(Math.min(2,before.size()-1)));
  assertEquals(parent.getSortOrder(),mapper.findByIdNode(parent.getId()).getSortOrder());
 }
}

