package com.crm.auth;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthMapper mapper;
    private final JwtUtil jwtUtil;

    // 所有一级功能模块权限 key（与前端路由 meta.permission 对应）
    private static final List<String> ALL_PERMISSIONS = List.of(
            "dashboard", "todo", "clue", "customer", 
            "product", "order", "approval", "data", "target", "setting", "assistant"
    );

    public Map<String, Object> login(LoginRequest request) {
        LoginEmployee employee = mapper.findForLogin(request.employeeNo().trim());
        if (employee == null) {
            throw new BusinessException("账号或密码错误");
        }
        if (!PasswordUtil.matches(request.password(), employee.getPasswordHash())) {
            throw new BusinessException("账号或密码错误");
        }
        if (employee.getStatus()!=1 || Integer.valueOf(0).equals(employee.getEmploymentStatus())) {
            throw new BusinessException("账号已停用，请联系管理员");
        }

        mapper.updateLastLogin(employee.getId());
        List<String> roles = mapper.findRolesByEmployeeId(employee.getId());
        List<String> permissions = resolvePermissions(employee.getId(), roles);

        LoginUserInfo userInfo = new LoginUserInfo(
                employee.getId(), employee.getEmployeeNo(), employee.getName(),
                employee.getDepartment(), employee.getPosition(), employee.getPhone(),
                employee.getEmail(), employee.getWechat(), employee.getGender(),
                employee.getBirth(), roles, permissions, employee.getAvatar(), employee.getRemark(),mapper.findRoleCodesByEmployeeId(employee.getId()),false
        );

        String token = jwtUtil.generate(employee.getId(), employee.getEmployeeNo(), employee.getName());
        return Map.of("token", token, "user", userInfo);
    }

    private List<String> resolvePermissions(Long employeeId, List<String> roles) {
        if (mapper.isSuperAdmin(employeeId)>0) {
            return new ArrayList<>(ALL_PERMISSIONS);
        }
        // 后端权限 code 是二级页面级（如 customer:list），这里取一级模块前缀
        List<String> codes = mapper.findPermissionCodesByEmployeeId(employeeId);
        List<String> modules = new ArrayList<>();
        for (String code : codes) {
            String module = code.contains(":") ? code.substring(0, code.indexOf(':')) : code;
            if (!modules.contains(module)) {
                modules.add(module);
            }
        }
        return modules;
    }

    public LoginUserInfo info() {
        LoginUser loginUser = LoginContext.get();
        if (loginUser == null) {
            throw new BusinessException("未登录");
        }
        LoginEmployee employee = mapper.findForLogin(mapper.employeeNoById(loginUser.getEmployeeId()));
        if (employee == null) {
            throw new BusinessException("用户不存在");
        }
        if (employee.getStatus()!=1 || Integer.valueOf(0).equals(employee.getEmploymentStatus())) return handoverInfo(employee);
        List<String> roles = mapper.findRolesByEmployeeId(employee.getId());
        List<String> permissions = resolvePermissions(employee.getId(), roles);
        return new LoginUserInfo(
                employee.getId(), employee.getEmployeeNo(), employee.getName(),
                employee.getDepartment(), employee.getPosition(), employee.getPhone(),
                employee.getEmail(), employee.getWechat(), employee.getGender(),
                employee.getBirth(), roles, permissions, employee.getAvatar(), employee.getRemark(),mapper.findRoleCodesByEmployeeId(employee.getId()),false
        );
    }

    @org.springframework.transaction.annotation.Transactional
    public LoginUserInfo updateProfile(UpdateProfileRequest request) {
        LoginUser loginUser = LoginContext.get();
        if (loginUser == null) {
            throw new BusinessException("未登录");
        }
        if (request.avatar()!=null) AvatarImages.validate(request.avatar());
        if (mapper.conflictingPhone(loginUser.getEmployeeId(), request.phone()) > 0)
            throw new BusinessException("手机号已被其他员工使用");
        mapper.updateProfile(loginUser.getEmployeeId(),
                emptyToNull(request.name()), emptyToNull(request.phone()),
                emptyToNull(request.email()), emptyToNull(request.wechat()),
                emptyToNull(request.gender()), emptyToNull(request.birth()),
                emptyToNull(request.remark()));
        if (request.avatar()!=null) mapper.updateAvatar(loginUser.getEmployeeId(),request.avatar());
        return info();
    }

    public void changePassword(ChangePasswordRequest request) {
        LoginUser loginUser = LoginContext.get();
        if (loginUser == null) {
            throw new BusinessException("未登录");
        }
        String hash = mapper.findPasswordHashById(loginUser.getEmployeeId());
        if (hash == null || !PasswordUtil.matches(request.oldPassword(), hash)) {
            throw new BusinessException("原密码错误");
        }
        mapper.updatePassword(loginUser.getEmployeeId(), PasswordUtil.encode(request.newPassword()));
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
    private LoginUserInfo handoverInfo(LoginEmployee e) {
        return new LoginUserInfo(e.getId(),e.getEmployeeNo(),e.getName(),e.getDepartment(),e.getPosition(),e.getPhone(),e.getEmail(),e.getWechat(),e.getGender(),e.getBirth(),List.of(),List.of("clue"),e.getAvatar(),e.getRemark(),List.of(),true);
    }
}
