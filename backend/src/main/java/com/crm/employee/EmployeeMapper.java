package com.crm.employee;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EmployeeMapper {
    String DEPARTMENT_SCOPE = """
        <script>
        WITH RECURSIVE department_scope AS (
            SELECT id FROM sys_department WHERE id=#{departmentId}
            UNION DISTINCT
            SELECT d.id FROM sys_department d JOIN department_scope s ON d.parent_id=s.id
        )
        """;
    String FILTER = """
        FROM v_employee_page e
        WHERE (#{keyword}='' OR LOCATE(#{keyword},e.name)&gt;0 OR LOCATE(#{keyword},e.employeeNo)&gt;0)
          AND (#{departmentId} IS NULL OR e.departmentId IN (SELECT id FROM department_scope))
        """;

    @Select(DEPARTMENT_SCOPE + "SELECT COUNT(*) " + FILTER + "</script>")
    long countPage(String keyword, Long departmentId);

    @Select(DEPARTMENT_SCOPE + "SELECT e.* " + FILTER + " ORDER BY e.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Employee> page(String keyword, Long departmentId, int limit, long offset);

    @Select("""
        <script>
        SELECT er.employee_id AS employeeId,r.id,r.name,r.code
        FROM sys_employee_role er JOIN sys_role r ON r.id=er.role_id
        WHERE er.employee_id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
        ORDER BY er.employee_id,r.id
        </script>
        """)
    List<EmployeeRole> rolesForEmployees(@Param("ids") List<Long> ids);

    @Select("SELECT COUNT(*) FROM sys_employee WHERE (username=#{username} OR mobile=#{username}) AND (#{excludedId} IS NULL OR id<>#{excludedId})")
    int countUsername(String username, Long excludedId);

    @Select("SELECT COUNT(*) FROM sys_employee WHERE employee_no=#{employeeNo} AND id<>#{excludedId}")
    int countOtherEmployeeNo(String employeeNo, Long excludedId);
    @Update("UPDATE crm_lead SET owner_id=NULL,owner_name=NULL,in_pool=1,enter_pool_time=NOW(),pool_reason='销售离职释放，急需尽快分配' WHERE owner_id=#{id} AND in_pool=0 AND status<>'已转化'")
    void releaseLeads(Long id);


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
        UPDATE sys_employee SET employee_no=#{employeeNo}, name=#{name}, department_id=#{departmentId},
            mobile=#{mobile}, username=#{username}, email=#{email}, position=#{position},
            wechat=#{wechat}, birth=#{birth}, gender=#{gender}, remark=#{remark},
            status=#{accountStatus}
        WHERE id=#{id}
        """)
    void update(EmployeeEntity e);

    @Update("UPDATE sys_employee SET password_hash=#{passwordHash} WHERE id=#{id}")
    void updatePassword(Long id, String passwordHash);

    @Insert("INSERT INTO sys_password_reset_event(employee_id,operator_id,reason) VALUES(#{employeeId},#{operatorId},#{reason})")
    void recordPasswordReset(Long employeeId, Long operatorId, String reason);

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
