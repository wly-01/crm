package com.crm.role;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RoleMapper {
    @Select("SELECT id FROM sys_permission ORDER BY id FOR UPDATE")
    List<Long> lockPermissionIds();
    record Member(Long id,String name,String employeeNo) {}
    @Select("SELECT e.id,e.name,e.employee_no AS employeeNo FROM sys_employee_role er JOIN sys_employee e ON e.id=er.employee_id WHERE er.role_id=#{roleId} ORDER BY e.id")
    List<Member> members(Long roleId);
    @Insert("INSERT IGNORE INTO sys_employee_role(employee_id,role_id) VALUES(#{employeeId},#{roleId})")
    void addEmployee(Long employeeId,Long roleId);
    @Delete("DELETE FROM sys_employee_role WHERE employee_id=#{employeeId} AND role_id=#{roleId}")
    void removeEmployee(Long employeeId,Long roleId);
    @Select("SELECT id FROM sys_role ORDER BY id FOR UPDATE")
    List<Long> lockRoles();
    @Insert("INSERT IGNORE INTO sys_employee_role(employee_id,role_id) SELECT employee_id,#{targetId} FROM sys_employee_role WHERE role_id=#{sourceId}")
    void copyEmployees(Long sourceId,Long targetId);
    @Delete("DELETE FROM sys_employee_role WHERE role_id=#{roleId}")
    void removeEmployees(Long roleId);

    @Select("SELECT r.* FROM v_role_page r LEFT JOIN sys_role_display_order s ON s.role_id=r.id ORDER BY COALESCE(s.sort_order,2147483647),r.id")
    List<Role> findAll();

    @Insert("INSERT INTO sys_role_display_order(role_id,sort_order) VALUES(#{id},#{position}) ON DUPLICATE KEY UPDATE sort_order=#{position}")
    void saveDisplayOrder(Long id,int position);

    @Select("SELECT * FROM v_role_page WHERE id = #{id}")
    Role findById(Long id);

    @Select("SELECT permission_id FROM sys_role_permission WHERE role_id = #{roleId}")
    List<Long> findPermissionIdsByRoleId(Long roleId);

    @Select("SELECT COUNT(*) FROM sys_role WHERE code = #{code}")
    int countByCode(String code);

    @Select("SELECT id, parent_id AS parentId, name, code, icon, type, sort_order AS sortOrder, status FROM sys_permission ORDER BY sort_order, id")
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

    // ============ 菜单管理 ============
    // 更新菜单项元数据（名称/图标/排序/启停用）
    @Update("""
        UPDATE sys_permission SET name=#{name}, icon=#{icon}, sort_order=#{sortOrder}, status=#{status}
        WHERE id=#{id}
        """)
    void updateMenu(Long id, String name, String icon, Integer sortOrder, Integer status);

    // 查询菜单的 parent_id（用于同级连续重排）
    @Select("SELECT parent_id AS parentId, sort_order AS sortOrder FROM sys_permission WHERE id=#{id}")
    PermissionNode findMenuSort(Long id);

    // 按 id 查询权限节点
    @Select("SELECT id, parent_id AS parentId, name, code, icon, type, sort_order AS sortOrder, status FROM sys_permission WHERE id=#{id}")
    PermissionNode findByIdNode(Long id);

    // 查同级（相同 parent_id）所有菜单 id，按 sort_order, id 排序
    @Select("""
        SELECT id FROM sys_permission
        WHERE (parent_id = #{parentId} OR (parent_id IS NULL AND #{parentId} IS NULL))
        ORDER BY sort_order ASC, id ASC
        """)
    List<Long> findSiblingIds(Long parentId);

    // 更新单条菜单的 sort_order（连续重排用）
    @Update("UPDATE sys_permission SET sort_order = #{sortOrder} WHERE id = #{id}")
    void updateSortOrder(Long id, Integer sortOrder);

    // ============ 权限增删 ============
    // 校验权限编码是否已存在
    @Select("SELECT COUNT(*) FROM sys_permission WHERE code = #{code}")
    int countPermissionByCode(String code);

    // 新建权限节点（支持挂到任意父级形成多级）
    @Insert("""
        INSERT INTO sys_permission(parent_id, name, code, icon, type, sort_order, status)
        VALUES(#{parentId}, #{name}, #{code}, #{icon}, #{type}, #{sortOrder}, #{status})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertPermissionNode(PermissionNode node);

    // 统计某权限下的子节点数量
    @Select("SELECT COUNT(*) FROM sys_permission WHERE parent_id = #{parentId}")
    int countChildren(Long parentId);

    // 删除权限节点
    @Delete("DELETE FROM sys_permission WHERE id = #{id}")
    void deletePermissionNode(Long id);

    // 删除该权限下的所有角色权限关联
    @Delete("DELETE FROM sys_role_permission WHERE permission_id = #{permissionId}")
    void deletePermissionRoles(Long permissionId);

    // ============ 主题配置 ============
    @Select("SELECT id, primary_color AS primaryColor, sidebar_bg AS sidebarBg, sidebar_text AS sidebarText, logo_text AS logoText, font_size AS fontSize FROM sys_theme_config WHERE id=1")
    ThemeConfig findThemeConfig();

    @Update("""
        UPDATE sys_theme_config SET primary_color=#{primaryColor}, sidebar_bg=#{sidebarBg},
            sidebar_text=#{sidebarText}, logo_text=#{logoText}, font_size=#{fontSize}
        WHERE id=1
        """)
    void updateThemeConfig(ThemeConfig config);
}
