package com.crm.role;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RoleMapper {

    @Select("SELECT * FROM v_role_page ORDER BY id")
    List<Role> findAll();

    @Select("SELECT * FROM v_role_page WHERE id = #{id}")
    Role findById(Long id);

    @Select("SELECT permission_id FROM sys_role_permission WHERE role_id = #{roleId}")
    List<Long> findPermissionIdsByRoleId(Long roleId);

    @Select("SELECT COUNT(*) FROM sys_role WHERE code = #{code}")
    int countByCode(String code);

    @Select("SELECT id, parent_id AS parentId, name, code, type, sort_order AS sortOrder FROM sys_permission WHERE status=1 ORDER BY sort_order, id")
    List<PermissionNode> findAllPermissions();

    @Insert("""
        INSERT INTO sys_role(name, code, description, status)
        VALUES(#{name}, #{code}, #{desc}, #{statusValue})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Role role);

    @Update("""
        UPDATE sys_role SET name=#{name}, description=#{desc}, status=#{statusValue}
        WHERE id=#{id}
        """)
    void update(Role role);

    @Insert("INSERT INTO sys_role_permission(role_id, permission_id) VALUES(#{roleId}, #{permissionId})")
    void insertPermission(Long roleId, Long permissionId);

    @Delete("DELETE FROM sys_role_permission WHERE role_id=#{roleId}")
    void deletePermissions(Long roleId);

    @Select("SELECT COUNT(*) FROM sys_employee_role WHERE role_id=#{roleId}")
    int countEmployees(Long roleId);

    @Delete("DELETE FROM sys_role WHERE id=#{id}")
    void delete(Long id);
}
