package com.crm.lead;

import com.crm.auth.LoginContext;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeadService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final LeadMapper mapper;
    private final com.crm.customer.FollowMapper followRecords;
    private final com.crm.auth.DataScope scope;
    private final com.crm.auth.BusinessAccess access;
    private final com.crm.auth.AuthMapper employees;
    private final com.crm.customer.CustomerService customers;
    public List<LeadMapper.Assignee> handoverTargets() {return mapper.colleagues(access.employeeId());}

    @Transactional
    public void batchAssign(List<Long> ids,Long targetId,boolean fromPool) {
        access.requireOperator();
        if(fromPool && !access.canAssignPool()) throw new BusinessException("仅运营人员或系统管理员可分配线索池线索");
        requireSalesTarget(targetId);
        String name=employees.activeEmployeeName(targetId);
        if (name==null) throw new BusinessException("目标员工必须为正常在职状态");
        if (!fromPool) {
            Long department=employees.departmentId(access.employeeId());
            if (targetId.equals(access.employeeId()) || department==null || !department.equals(employees.departmentId(targetId)))
                throw new BusinessException("只能交接给同部门的其他在职同事");
        }
        if (ids==null || ids.isEmpty()) throw new BusinessException("请勾选线索");
        var selected=ids.stream().distinct().sorted().toList();
        var leads=new java.util.ArrayList<Lead>();
        for (Long id:selected) {
            mapper.lock(id);
            var lead=mapper.findById(id);
            if (lead==null || "已转化".equals(lead.getStatus())) throw new BusinessException("线索不存在或已转化，请刷新");
            if (fromPool ? !Integer.valueOf(1).equals(lead.getInPool()) : !Integer.valueOf(0).equals(lead.getInPool()) || !java.util.Objects.equals(lead.getOwnerId(),access.employeeId()))
                throw new BusinessException("所选线索归属已变化或不属于本人，请刷新");
            leads.add(lead);
        }
        for (var lead:leads) {
            lead.setOwnerId(targetId);lead.setOwnerName(name);lead.setInPool(0);
            lead.setEnterPoolTime(null);lead.setPoolReason(null);mapper.updatePool(lead);
        }
    }

    public List<LeadMapper.Assignee> assignees() {
        access.requireOperator();
        return mapper.assignees();
    }

    @Transactional
    public com.crm.customer.Customer convert(Long id) {
        mapper.lock(id);
        var lead = detail(id);
        if ("已转化".equals(lead.getStatus())) throw new BusinessException("该线索已转化");
        if(Integer.valueOf(1).equals(lead.getInPool()))throw new BusinessException("请先领取或分配线索，再转为客户");
        var customer = customers.create(new com.crm.customer.CustomerRequest(lead.getName(),null,null,
                lead.getContact(),lead.getContact(),lead.getOwnerId(),lead.getOwnerName(),"由线索转化"));
        lead.setStatus("已转化");
        mapper.update(lead);
        mapper.conversionLink(id,customer.getId());
        followRecords.inheritLeadFollows(id,customer.getId(),customer.getName());
        followRecords.touchCustomer(customer.getId());
        return customer;
    }

    @Transactional
    public Lead assign(Long id, Long employeeId) {
        access.requireOperator();
        mapper.lock(id);
        var lead = detail(id);
        if("已转化".equals(lead.getStatus()))throw new BusinessException("已转化线索不能重新分配，请在客户中维护");
        if(Integer.valueOf(1).equals(lead.getInPool()) && !access.canAssignPool()) throw new BusinessException("仅运营人员或系统管理员可分配线索池线索");
        String name = employees.activeEmployeeName(employeeId);
        if (name == null) throw new BusinessException("请选择正常在职的销售人员");
        var roles = employees.findRoleCodesByEmployeeId(employeeId);
        if (!roles.contains("ROLE_SALESPERSON") && !roles.contains("ROLE_SALES") && !roles.contains("ROLE_SALES_MANAGER"))
            throw new BusinessException("负责人须拥有销售角色");
        if(!Integer.valueOf(1).equals(lead.getInPool()) && scope.manager() && !access.admin() && !scope.owner(employeeId))throw new BusinessException("不能将部门线索分配给数据范围外员工");
        lead.setOwnerId(employeeId);
        lead.setOwnerName(name);
        lead.setInPool(0);
        lead.setEnterPoolTime(null);
        lead.setPoolReason(null);
        mapper.updatePool(lead);
        return lead;
    }

    public List<Lead> list(String keyword, String source, String status, String owner) {
        return list(keyword,source,status).stream().filter(l->match(owner,l.getOwnerName(),l.getOwnerEmployeeNo())).toList();
    }
    public List<Lead> list(String keyword, String source, String status) {
        var list = mapper.findAll();
        return list.stream()
                .filter(l -> access.canReadLead(l.getOwnerId()))
                .filter(l -> match(keyword, l.getName(), l.getCompany(), l.getContact()))
                .filter(l -> source == null || source.isBlank() || source.equals(l.getSource()))
                .filter(l -> status == null || status.isBlank() || status.equals(l.getStatus()))
                .toList();
    }

    public List<Lead> pool(String keyword) {
        if(!access.operator() && !access.sales()) throw new BusinessException("没有线索池权限");
        var list = mapper.findPool().stream().filter(l->access.operator() || "无人跟进超期".equals(l.getPoolReason())).toList();
        if (keyword == null || keyword.isBlank()) return list;
        return list.stream()
                .filter(l -> match(keyword, l.getName(), l.getCompany(), l.getContact()))
                .toList();
    }

    public Lead detail(Long id) {
        var lead = mapper.findById(id);
        if (lead == null) throw new BusinessException("线索不存在");
        if(Integer.valueOf(1).equals(lead.getInPool())){if(!access.operator() && !access.sales())throw new BusinessException("没有线索池查看权限");}else access.checkLead(lead.getOwnerId());
        return lead;
    }

    @Transactional
    public Lead create(LeadRequest request) {
        if(!access.canCreateLead()) throw new BusinessException("仅运营人员或系统管理员可新增线索");
        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException("线索名称不能为空");
        }
        var lead = new Lead();
        fill(lead, request);
        lead.setInPool(0);
        lead.setStatus(request.status() == null || request.status().isBlank() ? "新线索" : request.status());
        if(!access.operator()) {
            lead.setOwnerId(access.employeeId());lead.setOwnerName(employees.activeEmployeeName(access.employeeId()));
        }
        if(lead.getOwnerId()==null) {lead.setInPool(1);lead.setEnterPoolTime(LocalDateTime.now().format(FMT));lead.setPoolReason("新录入，待运营分配");}
        lead.setStatus("新线索");
        mapper.insert(lead);
        return detail(lead.getId());
    }

    @Transactional
    public Lead update(Long id, LeadRequest request) {
        mapper.lock(id);
        var lead = detail(id);
        if(!access.operator() && !access.sales()) throw new BusinessException("没有维护线索权限");
        if("已转化".equals(lead.getStatus()) || "已转化".equals(request.status())) throw new BusinessException("已转化线索不能编辑，请使用转客户操作");
        if(Integer.valueOf(1).equals(lead.getInPool()) && !access.canAssignPool()) throw new BusinessException("没有维护线索池的权限");
        boolean firstContact=!"已联系".equals(lead.getStatus()) && "已联系".equals(request.status());
        fill(lead, request);
        mapper.updatePool(lead);
        mapper.update(lead);
        if(firstContact)mapper.markContacted(id);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        if(followRecords.leadHistory(id)>0)throw new BusinessException("线索已有跟进记录，请保留业务历史，不能删除");
        access.requireOperator();
        detail(id);
        mapper.delete(id);
    }

    // 领取线索：从线索池分配给当前登录人
    @Transactional
    public Lead claim(Long id) {
        batchClaim(List.of(id));
        return mapper.findById(id);
    }

    @Transactional
    public void batchClaim(List<Long> ids) {
        if(!access.admin() && (!access.sales() || access.operator())) throw new BusinessException("仅销售人员或系统管理员可领取线索");
        if(ids==null || ids.isEmpty()) throw new BusinessException("请勾选需要领取的线索");
        var selected=new java.util.ArrayList<Lead>();
        for(Long id:ids.stream().distinct().sorted().toList()) {
            mapper.lock(id);
            var lead=mapper.findById(id);
            if(lead==null || !Integer.valueOf(1).equals(lead.getInPool()) || "已转化".equals(lead.getStatus())) throw new BusinessException("所选线索不存在或已被分配，请刷新后重试");
            if(!access.admin() && !"无人跟进超期".equals(lead.getPoolReason())) throw new BusinessException("只能领取无人跟进超期的线索");
            selected.add(lead);
        }
        String name=employees.activeEmployeeName(access.employeeId());
        if(name==null) throw new BusinessException("账号必须为正常在职状态");
        for(var lead:selected) {
            lead.setOwnerId(access.employeeId());lead.setOwnerName(name);
            lead.setInPool(0);lead.setEnterPoolTime(null);lead.setPoolReason(null);mapper.updatePool(lead);
        }
    }

    // 转入线索池
    @Transactional
    public Lead toPool(Long id, String reason) {
        access.requireOperator();
        mapper.lock(id);
        var lead = detail(id);
        if("已转化".equals(lead.getStatus()))throw new BusinessException("已转化线索不能重新入池，请在客户中维护");
        lead.setInPool(1);
        lead.setEnterPoolTime(LocalDateTime.now().format(FMT));
        lead.setPoolReason(reason == null || reason.isBlank() ? "无人跟进超期" : reason);
        lead.setOwnerId(null);
        lead.setOwnerName(null);
        mapper.updatePool(lead);
        return detail(id);
    }

    private void requireSalesTarget(Long id) {
        if(employees.activeEmployeeName(id)==null || employees.findRoleCodesByEmployeeId(id).stream().noneMatch(r->List.of("ROLE_SALESPERSON","ROLE_SALES_MANAGER","ROLE_SALES").contains(r)))
            throw new BusinessException("接收人必须为正常在职销售人员");
    }
    private void fill(Lead lead, LeadRequest request) {
        lead.setName(request.name());
        lead.setCompany(emptyToNull(request.company()));
        lead.setContact(emptyToNull(request.contact()));
        lead.setSource(emptyToNull(request.source()));
        lead.setStatus(request.status());
        if (access.operator() && request.ownerId() != null) {
            String name = employees.activeEmployeeName(request.ownerId());
            if (name == null) throw new BusinessException("负责人必须为正常在职员工");
            var roles = employees.findRoleCodesByEmployeeId(request.ownerId());
            if (roles.stream().noneMatch(r -> List.of("ROLE_SALESPERSON","ROLE_SALES","ROLE_SALES_MANAGER").contains(r)))
                throw new BusinessException("负责人须拥有销售角色");
            lead.setOwnerId(request.ownerId());
            lead.setOwnerName(name);
        } else if (lead.getId() == null) {
            lead.setOwnerId(null);
            lead.setOwnerName(null);
        }
        lead.setRemark(emptyToNull(request.remark()));
    }

    private boolean match(String keyword, String... fields) {
        if (keyword == null || keyword.isBlank()) return true;
        for (String f : fields) {
            if (f != null && f.contains(keyword.trim())) return true;
        }
        return false;
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
