package com.crm.auth;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AuthMapper {

    @Select("""
        SELECT e.id, e.employee_no AS employeeNo, e.username, e.password_hash AS passwordHash,
               e.name, e.status, e.employment_status AS employmentStatus,
               d.name AS department, e.position, e.mobile AS phone, e.email, e.wechat,
               e.gender, DATE_FORMAT(e.birth,'%Y-%m-%d') AS birth
        FROM sys_employee e
        LEFT JOIN sys_department d ON d.id=e.department_id
        WHERE e.employee_no = #{employeeNo}
        """)
    LoginEmployee findForLogin(String employeeNo);

    @Select("""
        SELECT r.name
        FROM sys_employee_role er
        JOIN sys_role r ON r.id=er.role_id AND r.status=1
        WHERE er.employee_id = #{employeeId}
        ORDER BY r.id
        """)
    List<String> findRolesByEmployeeId(Long employeeId);

    @Select("""
        SELECT DISTINCT p.code
        FROM sys_employee_role er
        JOIN sys_role_permission rp ON rp.role_id=er.role_id
        JOIN sys_permission p ON p.id=rp.permission_id AND p.status=1
        WHERE er.employee_id = #{employeeId}
        ORDER BY p.code
        """)
    List<String> findPermissionCodesByEmployeeId(Long employeeId);

    @Select("SELECT COUNT(*) FROM sys_role r WHERE r.status=1 AND r.name='系统管理员' AND r.id IN (SELECT role_id FROM sys_employee_role WHERE employee_id=#{employeeId})")
    int isSuperAdmin(Long employeeId);

    @Select("SELECT password_hash AS passwordHash FROM sys_employee WHERE id = #{id}")
    String findPasswordHashById(Long id);

    @Update("""
        UPDATE sys_employee SET name=#{name}, mobile=#{phone}, username=#{phone},
            email=#{email}, wechat=#{wechat}, gender=#{gender}, birth=#{birth}, position=#{position}
        WHERE id=#{id}
        """)
    void updateProfile(Long id, String name, String phone, String email, String wechat,
                       String gender, String birth, String position);

    @Update("UPDATE sys_employee SET password_hash=#{passwordHash} WHERE id=#{id}")
    void updatePassword(Long id, String passwordHash);
}
