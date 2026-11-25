package com.crm.employee;

import com.crm.auth.PasswordUtil;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {
    private final EmployeeMapper mapper;
    @Transactional
    public void resetPassword(Long id, String password, String reason) {
        requireAdmin();
        detail(id);
        if (password == null || password.isBlank() || password.length() < 6 || password.length() > 20)
            throw new BusinessException("密码长度需在6-20位之间");
        if (reason == null || reason.isBlank() || reason.length() > 500)
            throw new BusinessException("请填写身份核实及重置原因，不超过500字");
        mapper.updatePassword(id, PasswordUtil.encode(password));
        mapper.recordPasswordReset(id, com.crm.auth.LoginContext.get().getEmployeeId(), reason.trim());
    }
    private final com.crm.auth.AuthMapper authMapper;
    private void requireAdmin() {
        if (authMapper.isSuperAdmin(com.crm.auth.LoginContext.get().getEmployeeId())==0)
            throw new BusinessException("仅超级管理员可维护员工资料");
    }

    public List<Employee> list() {
        List<Employee> employees = mapper.findAll();
        attachRoles(employees);
        return employees;
    }

    public record Page(List<Employee> items, long total, int page, int pageSize) {}

    @Transactional(readOnly = true)
    public Page page(int page, int pageSize, String keyword, Long departmentId) {
        if (page < 1 || pageSize < 1 || pageSize > 100)
            throw new BusinessException("页码须大于0，每页条数须在1至100之间");
        String search = keyword == null ? "" : keyword.trim();
        if (search.length() > 100) throw new BusinessException("搜索内容不能超过100字");
        long total = mapper.countPage(search, departmentId);
        int actual = (int)Math.min(page, Math.max(1L, (total + pageSize - 1) / pageSize));
        var rows = mapper.page(search, departmentId, pageSize, (long)(actual - 1) * pageSize);
        attachRoles(rows);
        return new Page(rows, total, actual, pageSize);
    }

    private void attachRoles(List<Employee> rows) {
        if (rows.isEmpty()) return;
        var roles = mapper.rolesForEmployees(rows.stream().map(Employee::getId).toList()).stream()
                .collect(java.util.stream.Collectors.groupingBy(EmployeeRole::getEmployeeId));
        rows.forEach(e -> e.setRoles(new java.util.ArrayList<>(roles.getOrDefault(e.getId(), List.of()))));
    }

    public Employee detail(Long id) {
        Employee e = mapper.findById(id);
        if (e == null) throw new BusinessException("员工不存在");
        e.setRoles(mapper.findRolesByEmployeeId(id));
        return e;
    }

    @Transactional
    public Employee create(EmployeeRequest request) {
        requireAdmin();
        if (mapper.countUsername(request.phone(), null) > 0) throw new BusinessException("手机号已被其他员工使用");
        String initialPassword = request.password() == null || request.password().isBlank()
                ? "123456" : request.password();
        if (initialPassword.length() < 6 || initialPassword.length() > 20) {
            throw new BusinessException("密码长度需在6-20位之间");
        }

        String employeeNo = request.employeeNo() == null || request.employeeNo().isBlank()
                ? generateEmployeeNo()
                : request.employeeNo().trim();
        if (mapper.countByEmployeeNo(employeeNo) > 0) {
            throw new BusinessException("员工编号已存在");
        }
        EmployeeEntity e = new EmployeeEntity();
        fill(e, request);
        e.setEmployeeNo(employeeNo);
        e.setUsername(phoneOrUsername(request));
        e.setPasswordHash(PasswordUtil.encode(initialPassword));
        mapper.insert(e);

        saveRoles(e.getId(), request.roleIds());
        return detail(e.getId());
    }

    @Transactional
    public Employee update(Long id, EmployeeRequest request) {
        requireAdmin();
        var existing=detail(id);
        EmployeeEntity e = new EmployeeEntity();
        e.setId(id);
        String employeeNo=request.employeeNo()==null || request.employeeNo().isBlank() ? existing.getEmployeeNo() : request.employeeNo().trim();
        e.setEmployeeNo(employeeNo);
        if (mapper.countOtherEmployeeNo(employeeNo, id) > 0) throw new BusinessException("员工编号已存在");
        if (mapper.countUsername(request.phone(), id) > 0) throw new BusinessException("手机号已被其他员工使用");
        mapper.findById(id); // 校验存在
        fill(e, request);
        // 编辑时保留原 employee_no 和 username 的唯一性：username 随手机号变化
        e.setUsername(phoneOrUsername(request));
        mapper.update(e);
        if(e.getAccountStatus()!=1) mapper.releaseLeads(id);

        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 6 || request.password().length() > 20) {
                throw new BusinessException("密码长度需在6-20位之间");
            }
            mapper.updatePassword(id, PasswordUtil.encode(request.password()));
        }

        mapper.deleteRoles(id);
        saveRoles(id, request.roleIds());
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        requireAdmin();
        mapper.findById(id);
        mapper.releaseLeads(id);
        mapper.deleteRoles(id);
        mapper.delete(id);
    }

    private void fill(EmployeeEntity e, EmployeeRequest request) {
        e.setName(request.name().trim());
        e.setDepartmentId(request.departmentId());
        e.setMobile(emptyToNull(request.phone()));
        e.setEmail(emptyToNull(request.email()));
        e.setPosition(emptyToNull(request.position()));
        e.setWechat(emptyToNull(request.wechat()));
        e.setBirth(emptyToNull(request.birth()));
        e.setGender(emptyToNull(request.gender()));
        e.setRemark(emptyToNull(request.remark()));
        e.setAccountStatus(request.accountStatus() == null ? 1 : request.accountStatus());
    }

    private String phoneOrUsername(EmployeeRequest request) {
        String phone = emptyToNull(request.phone());
        return phone != null ? phone : ("u" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
    }

    // 自动生成员工编号：E + (所有编号中最大数字后缀 + 1)；若已存在则继续递增，直到找到未占用的编号
    private String generateEmployeeNo() {
        int max = 0;
        for (String no : mapper.findAllEmployeeNos()) {
            int suffix = extractNumericSuffix(no);
            if (suffix > max) max = suffix;
        }
        int next = max <= 0 ? 1001 : max + 1;
        String candidate = "E" + next;
        // 跳过已存在的编号，最多尝试 10000 次
        int guard = 0;
        while (mapper.countByEmployeeNo(candidate) > 0 && guard++ < 10000) {
            next++;
            candidate = "E" + next;
        }
        return candidate;
    }

    // 提取编号末尾的数字后缀，如 "E1006" -> 1006, "1005" -> 1005, 无数字则返回 0
    private int extractNumericSuffix(String no) {
        if (no == null) return 0;
        int i = no.length() - 1;
        while (i >= 0 && Character.isDigit(no.charAt(i))) i--;
        String digits = no.substring(i + 1);
        try {
            return digits.isEmpty() ? 0 : Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void saveRoles(Long employeeId, List<Long> roleIds) {
        if (roleIds != null) {
            roleIds.forEach(roleId -> mapper.insertRole(employeeId, roleId));
        }
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
