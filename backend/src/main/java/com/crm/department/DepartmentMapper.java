package com.crm.department;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface DepartmentMapper {
    @Select("SELECT * FROM v_department_page ORDER BY sortOrder, id")
    List<Department> findAll();

    @Select("SELECT * FROM v_department_page WHERE id = #{id}")
    Department findById(Long id);

    @Insert("""
        INSERT INTO sys_department(parent_id, name, manager, code)
        VALUES(#{parentId}, #{name}, #{manager}, #{code})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Department department);

    @Update("""
        UPDATE sys_department SET parent_id=#{parentId}, name=#{name}, manager=#{manager}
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
}
