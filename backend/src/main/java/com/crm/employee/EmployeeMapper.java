package com.crm.employee;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EmployeeMapper {

    @Select("SELECT * FROM v_employee_page ORDER BY id DESC")
    List<Employee> findAll();

    @Select("SELECT * FROM v_employee_page WHERE id = #{id}")
    Employee findById(Long id);

    @Select("SELECT * FROM v_employee_page WHERE employee_no = #{employeeNo} LIMIT 1")
    Employee findByEmployeeNo(String employeeNo);

    @Select("""
        SELECT r.id, r.name, r.code
        FROM sys_employee_role er
        JOIN sys_role r ON r.id=er.role_id
        WHERE er.employee_id = #{employeeId}
        ORDER BY r.id
        """)
    List<RoleBrief> findRolesByEmployeeId(Long employeeId);

    @Select("SELECT mobile FROM sys_employee WHERE id = #{id}")
    String findMobileById(Long id);

    @Insert("""
        INSERT INTO sys_employee(employee_no, username, password_hash, name, department_id,
            mobile, email, position, wechat, birth, gender, remark, status, employment_status)
        VALUES(#{employeeNo}, #{username}, #{passwordHash}, #{name}, #{departmentId},
            #{mobile}, #{email}, #{position}, #{wechat}, #{birth}, #{gender}, #{remark},
            #{accountStatus}, 1)
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(EmployeeEntity e);

    @Update("""
        UPDATE sys_employee SET name=#{name}, department_id=#{departmentId},
            mobile=#{mobile}, username=#{username}, email=#{email}, position=#{position},
            wechat=#{wechat}, birth=#{birth}, gender=#{gender}, remark=#{remark},
            status=#{accountStatus}
        WHERE id=#{id}
        """)
    void update(EmployeeEntity e);

    @Update("UPDATE sys_employee SET password_hash=#{passwordHash} WHERE id=#{id}")
    void updatePassword(Long id, String passwordHash);

    @Insert("INSERT INTO sys_employee_role(employee_id, role_id) VALUES(#{employeeId}, #{roleId})")
    void insertRole(Long employeeId, Long roleId);

    @Delete("DELETE FROM sys_employee_role WHERE employee_id=#{employeeId}")
    void deleteRoles(Long employeeId);

    @Delete("DELETE FROM sys_employee WHERE id=#{id}")
    void delete(Long id);

    @Select("SELECT COUNT(*) FROM sys_employee WHERE employee_no = #{employeeNo}")
    int countByEmployeeNo(String employeeNo);

    // 查询所有非空员工编号，供 Java 端解析最大数字后缀
    @Select("SELECT employee_no FROM sys_employee WHERE employee_no IS NOT NULL AND employee_no != ''")
    List<String> findAllEmployeeNos();
}
