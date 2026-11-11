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

    public List<Employee> list() {
        List<Employee> employees = mapper.findAll();
        employees.forEach(e -> e.setRoles(mapper.findRolesByEmployeeId(e.getId())));
        return employees;
    }

    public Employee detail(Long id) {
        Employee e = mapper.findById(id);
        if (e == null) throw new BusinessException("员工不存在");
        e.setRoles(mapper.findRolesByEmployeeId(id));
        return e;
    }

    @Transactional
    public Employee create(EmployeeRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new BusinessException("新增员工请设置初始密码");
        }
        if (request.password().length() < 6 || request.password().length() > 20) {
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
        e.setPasswordHash(PasswordUtil.encode(request.password()));
        mapper.insert(e);

        saveRoles(e.getId(), request.roleIds());
        return detail(e.getId());
    }

    @Transactional
    public Employee update(Long id, EmployeeRequest request) {
        EmployeeEntity e = new EmployeeEntity();
        e.setId(id);
        mapper.findById(id); // 校验存在
        fill(e, request);
        // 编辑时保留原 employee_no 和 username 的唯一性：username 随手机号变化
        e.setUsername(phoneOrUsername(request));
        mapper.update(e);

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
        mapper.findById(id);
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
