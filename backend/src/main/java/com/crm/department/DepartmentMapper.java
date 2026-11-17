package com.crm.department;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface DepartmentMapper {
    @Select("SELECT v.id,v.parentId,v.name,COALESCE(e.name,v.manager) AS manager,d.manager_id,v.memberCount,v.createTime,v.code,v.sortOrder,v.status FROM v_department_page v JOIN sys_department d ON d.id=v.id LEFT JOIN sys_employee e ON e.id=d.manager_id ORDER BY v.sortOrder,v.id")
    List<Department> findAll();

    @Select("SELECT v.id,v.parentId,v.name,COALESCE(e.name,v.manager) AS manager,d.manager_id,v.memberCount,v.createTime,v.code,v.sortOrder,v.status FROM v_department_page v JOIN sys_department d ON d.id=v.id LEFT JOIN sys_employee e ON e.id=d.manager_id WHERE v.id=#{id}")
    Department findById(Long id);

    @Insert("""
        INSERT INTO sys_department(parent_id, name, manager, manager_id, code)
        VALUES(#{parentId}, #{name}, #{manager}, #{managerId}, #{code})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Department department);

    @Update("""
        UPDATE sys_department SET parent_id=#{parentId}, name=#{name}, manager=#{manager}, manager_id=#{managerId}
        WHERE id=#{id}
        """)
    void update(Department department);

    @Select("SELECT COUNT(*) FROM sys_department WHERE parent_id=#{id}")
    long countChildren(Long id);

    @Select("SELECT COUNT(*) FROM sys_employee WHERE department_id=#{id}")
    long countEmployees(Long id);

    @Delete("DELETE FROM sys_department WHERE id=#{id}")
    void delete(Long id);

    // 串行处理部门结构变更，避免两个请求同时移动部门形成循环。
    @Select("SELECT id FROM sys_department ORDER BY id FOR UPDATE")
    List<Long> lockDepartments();
    @Select("SELECT id,name,employee_no AS employeeNo,position,mobile AS phone,email,avatar FROM sys_employee WHERE id=#{id}")
    ManagerInfo managerInfo(Long id);
    record ManagerInfo(Long id,String name,String employeeNo,String position,String phone,String email,String avatar) {}
}
