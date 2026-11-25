package com.crm.common;
import com.crm.auth.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;
@Component @RequiredArgsConstructor public class ListPages {
 private final ListPageMapper db;private final DataScope scope;private final DataScopeMapper scopes;private final BusinessAccess access;
 public Map<String,Object> query(String kind,int page,int size,String keyword,String status){var q=new HashMap<String,Object>();q.put("kind",kind);q.put("page",Math.max(1,page));q.put("pageSize",Math.max(1,Math.min(100,size)));q.put("keyword",keyword==null?"":keyword.trim().substring(0,Math.min(keyword.trim().length(),200)));q.put("status",status==null?"":status);q.put("employee",access.employeeId());
 q.put("owners",scope.readOrder(null)?null:scope.manager()?scopes.managedEmployees(access.employeeId()):scope.readOrder(access.employeeId())?List.of(access.employeeId()):List.of());
 q.put("customerOwners",scope.readCustomer(null)?null:scope.manager()?scopes.managedEmployees(access.employeeId()):scope.readCustomer(access.employeeId())?List.of(access.employeeId()):List.of());return q;}
 public Map<String,Object> page(Map<String,Object> q){long total=db.count(q);int size=(int)q.get("pageSize");int page=(int)Math.min((int)q.get("page"),Math.max(1,(total+size-1)/size));q.put("offset",((long)page-1)*size);var out=new HashMap<String,Object>();out.put("items",db.rows(q));out.put("total",total);out.put("page",page);out.put("pageSize",size);return out;}
 public List<Long> managed(){return scopes.managedEmployees(access.employeeId());}
}
