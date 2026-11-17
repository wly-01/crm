package com.crm.auth;
import com.crm.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;
@Service @RequiredArgsConstructor
public class LoginHistoryService {
 private final LoginHistoryMapper db;
 private final AuthMapper auth;
 public void record(String account,HttpServletRequest request,String result){
  var employee=auth.findForLogin(account.trim());
  String agent=Objects.toString(request.getHeader("User-Agent"),"未知浏览器");
  // Only trust the socket peer; arbitrary forwarded headers must not forge login IPs.
  String ip=Objects.toString(request.getRemoteAddr(),"未知");
  db.insert(employee==null?null:employee.getId(),ip.substring(0,Math.min(64,ip.length())),agent.substring(0,Math.min(500,agent.length())),result);
 }
 public Map<String,Object> mine(int page){
  if(page<1 || page>1000000)throw new BusinessException("页码无效");
  Long employee=LoginContext.get().getEmployeeId();
  return Map.of("total",db.count(employee),"rows",db.list(employee,(page-1)*10));
 }
}
