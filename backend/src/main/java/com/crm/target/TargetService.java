package com.crm.target;
import com.crm.auth.BusinessAccess;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Service @RequiredArgsConstructor
public class TargetService {
 private final TargetMapper mapper;private final com.crm.auth.DataScope scope;private final BusinessAccess access;
 public boolean canManage(){return access.admin() || access.director() || access.roleCodes().contains("ROLE_SALES_MANAGER");}
 private void requireManage(){if(!canManage())throw new BusinessException("仅系统管理员、销售总监和销售经理可管理业务目标");}
 public List<Map<String,Object>> list(){return mapper.list().stream().filter(t->scope.readTarget(scope.number(t.get("employee_id")))).toList();}
 public List<Map<String,Object>> staff(){return mapper.staff().stream().filter(t->scope.readTarget(scope.number(t.get("id")))).toList();}
 private void requireExisting(Long id){var row=mapper.lock(id);if(row==null || !scope.readTarget(scope.number(row.get("employee_id"))))throw new BusinessException("目标不存在或超出负责部门范围");}
 public record Request(Long employeeId,String name,String period,LocalDate startDate,BigDecimal amount) {}
 @Transactional public Long save(Long id,Request r){
  requireManage();if(id!=null)requireExisting(id);
  var employee=staff().stream().filter(e->Objects.equals(((Number)e.get("id")).longValue(),r.employeeId())).findFirst().orElseThrow(()->new BusinessException("请选择销售部门的在职销售人员"));
  if(r.name()==null || r.name().isBlank() || r.name().length()>150)throw new BusinessException("目标名称不能为空且不超过150字");
  if(r.period()==null || !List.of("月度","季度","年度").contains(r.period()) || r.startDate()==null)throw new BusinessException("请选择周期和开始月份");
  var start=r.startDate();if(start.getDayOfMonth()!=1 || r.period().equals("季度") && (start.getMonthValue()-1)%3!=0 || r.period().equals("年度") && start.getMonthValue()!=1)throw new BusinessException("月度从月初、季度从季初、年度从1月开始");
  if(r.amount()==null || r.amount().signum()<=0 || r.amount().scale()>2 || r.amount().compareTo(new BigDecimal("999999999999.99"))>0)throw new BusinessException("目标金额须大于0且最多两位小数");
  int months=r.period().equals("月度")?1:r.period().equals("季度")?3:12;
  var data=new HashMap<String,Object>();data.put("id",id);data.put("employeeId",r.employeeId());data.put("departmentId",employee.get("department_id"));data.put("name",r.name().trim());data.put("period",r.period());data.put("startDate",start);data.put("endDate",start.plusMonths(months).minusDays(1));data.put("amount",r.amount());data.put("createdBy",access.employeeId());
  if(mapper.duplicates(data)>0)throw new BusinessException("该员工在此周期已设置目标，请编辑已有目标");
  if(id==null)mapper.insert(data);else mapper.update(data);return ((Number)data.get("id")).longValue();
 }
 @Transactional public void delete(Long id){requireManage();requireExisting(id);mapper.delete(id);}
}
