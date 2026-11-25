package com.crm.auth;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;
@Component @RequiredArgsConstructor
public class DataScope {
 private final BusinessAccess access;
 private final DataScopeMapper db;
 public boolean manager(){return access.roleCodes().contains("ROLE_SALES_MANAGER");}
 public boolean owner(Long owner){return access.admin() || access.director() || owner!=null && (Objects.equals(owner,access.employeeId()) || manager() && db.managedEmployees(access.employeeId()).contains(owner));}
 public boolean readOrder(Long owner){if(access.admin() || access.director() || access.enterpriseOwner() || access.warehouse() || access.afterSales())return true;if(manager())return owner(owner);return access.roleCodes().stream().anyMatch(r->List.of("ROLE_FINANCE","ROLE_ORDER_SPECIALIST","ROLE_PRODUCT_ADMIN","ROLE_OPERATOR").contains(r)) || access.sales() && owner(owner);}
 public boolean writeOrder(Long owner){if(access.admin() || access.director())return true;if(manager())return owner(owner);return access.roleCodes().stream().anyMatch(r->List.of("ROLE_ORDER_SPECIALIST","ROLE_OPERATOR").contains(r)) || access.sales() && owner(owner);}
 public boolean readCustomer(Long owner){if(access.admin() || access.enterpriseOwner() || access.director())return true;if(manager())return owner(owner);return access.roleCodes().stream().anyMatch(r->List.of("ROLE_FINANCE","ROLE_ORDER_SPECIALIST","ROLE_OPERATOR").contains(r)) || access.sales() && owner(owner);}
 public boolean writeCustomer(Long owner){if(access.admin() || access.director())return true;if(manager())return owner(owner);return access.roleCodes().contains("ROLE_OPERATOR") || access.sales() && owner(owner);}
 public boolean readTarget(Long employee){return access.admin() || access.enterpriseOwner() || access.sales() && owner(employee);}
 public boolean publicPool(){return access.enterpriseOwner() || access.admin() || access.sales() || access.roleCodes().contains("ROLE_OPERATOR");}
 public Long number(Object v){return v==null?null:((Number)v).longValue();}
 public boolean customerVisible(Long id){var c=id==null?null:db.customer(id);return c!=null && readCustomer(number(c.get("owner_id")));}
 public void requireCustomer(Long id,boolean write){
  var c=id==null?null:write?db.lockCustomer(id):db.customer(id);
  if(c==null)throw new BusinessException("客户不存在或超出数据权限范围");
  Long owner=number(c.get("owner_id"));
  boolean allowed=write?writeCustomer(owner):readCustomer(owner);
  if(!allowed)throw new BusinessException("客户不存在或超出数据权限范围");
  if(write && number(c.get("in_pool"))==1)throw new BusinessException("请先领取公海客户再维护资料");
 }
 public boolean readLegacy(String no){var c=db.contract(no);return c!=null && readOrder(number(c.get("owner_id")));}
 public List<Map<String,Object>> owners(){return db.employees().stream().filter(e->writeCustomer(number(e.get("id")))).toList();}
 public Map<String,Object> description(){
  String customer=access.admin() || access.director()?"全部客户":manager()?"本人及负责部门客户":access.roleCodes().stream().anyMatch(r->List.of("ROLE_OPERATOR","ROLE_ORDER_SPECIALIST","ROLE_FINANCE").contains(r))?"按岗位查看跨部门客户，维护受角色限制":access.sales()?"本人负责的客户":"无销售客户资料访问范围";
  String order=access.admin() || access.director()?"全部订单":manager()?"本人及负责部门订单":access.roleCodes().stream().anyMatch(r->List.of("ROLE_OPERATOR","ROLE_ORDER_SPECIALIST","ROLE_FINANCE","ROLE_PRODUCT_ADMIN").contains(r))?"按岗位处理跨部门订单":access.sales()?"本人负责的订单":"无订单数据";
  return Map.of("canCreateCustomer",writeCustomer(access.employeeId()),"customer",customer,"order",order,"target",access.admin() || access.director()?"全部销售业绩":manager()?"本人及负责部门业绩":access.sales()?"本人业绩":"无销售业绩数据","owners",owners());
 }
}
