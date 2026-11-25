package com.crm.auth;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AuthMapper {
    @Select("SELECT id,name,employee_no AS employeeNo,password_hash AS passwordHash,status,employment_status AS employmentStatus FROM sys_employee WHERE id=#{id}")
    LoginEmployee sessionEmployee(Long id);
    @Select("SELECT COUNT(*) FROM crm_lead WHERE owner_id=#{id} AND in_pool=0 AND status<>'已转化'")
    int pendingLeads(Long id);
    @Select("SELECT department_id FROM sys_employee WHERE id=#{id}")
    Long departmentId(Long id);
    @Select("SELECT r.code FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id AND r.status=1 WHERE er.employee_id=#{employeeId}")
    List<String> findRoleCodesByEmployeeId(Long employeeId);
    @Select("SELECT employee_no FROM sys_employee WHERE id=#{id}")
    String employeeNoById(Long id);
    @Update("UPDATE sys_employee SET avatar=#{avatar} WHERE id=#{id}")
    void updateAvatar(Long id,String avatar);
    @Select("SELECT name FROM sys_employee WHERE id=#{id} AND status=1 AND employment_status=1")
    String activeEmployeeName(Long id);

    @Select("""
        SELECT e.id, e.employee_no AS employeeNo, e.username, e.password_hash AS passwordHash,
               e.name, e.status, e.employment_status AS employmentStatus,
               d.name AS department, e.position, e.mobile AS phone, e.email, e.wechat,
               e.gender, e.avatar, e.remark, DATE_FORMAT(e.birth,'%Y-%m-%d') AS birth
        FROM sys_employee e
        LEFT JOIN sys_department d ON d.id=e.department_id
        WHERE e.employee_no = #{employeeNo} OR e.username = #{employeeNo} OR e.mobile = #{employeeNo}
        ORDER BY CASE WHEN e.employee_no=#{employeeNo} THEN 0 WHEN e.username=#{employeeNo} THEN 1 ELSE 2 END,e.id
        LIMIT 1
        """)
    LoginEmployee findForLogin(String employeeNo);

    @Update("UPDATE sys_employee SET last_login_at=NOW() WHERE id=#{id}")
    void updateLastLogin(Long id);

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
        JOIN sys_role r ON r.id=er.role_id AND r.status=1
        JOIN sys_permission p ON p.id=rp.permission_id AND p.status=1
        WHERE er.employee_id = #{employeeId}
        ORDER BY p.code
        """)
    List<String> findPermissionCodesByEmployeeId(Long employeeId);

    @Select("SELECT COUNT(*) FROM sys_role r WHERE r.status=1 AND r.code='ROLE_ADMIN' AND r.id IN (SELECT role_id FROM sys_employee_role WHERE employee_id=#{employeeId})")
    int isSuperAdmin(Long employeeId);

    @Select("SELECT password_hash AS passwordHash FROM sys_employee WHERE id = #{id}")
    String findPasswordHashById(Long id);

    @Select("SELECT COUNT(*) FROM sys_employee WHERE id<>#{id} AND (username=#{phone} OR mobile=#{phone})")
    int conflictingPhone(Long id, String phone);

    @Update("""
        UPDATE sys_employee SET name=#{name}, mobile=#{phone}, username=#{phone},
            email=#{email}, wechat=#{wechat}, gender=#{gender}, birth=#{birth}, remark=#{remark}
        WHERE id=#{id}
        """)
    void updateProfile(Long id, String name, String phone, String email, String wechat,
                       String gender, String birth, String remark);

    @Update("UPDATE sys_employee SET password_hash=#{passwordHash} WHERE id=#{id}")
    void updatePassword(Long id, String passwordHash);
}
