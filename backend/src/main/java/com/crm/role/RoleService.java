package com.crm.role;

import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleMapper mapper;
    private final com.crm.auth.AuthMapper auth;

    @Transactional
    public void reorder(List<Long> ids) {
        if(auth.isSuperAdmin(com.crm.auth.LoginContext.get().getEmployeeId())==0)
            throw new BusinessException("仅系统管理员可调整角色顺序");
        var existing=mapper.lockRoles();
        if(ids==null || ids.stream().anyMatch(java.util.Objects::isNull) || ids.size()!=existing.size()
                || new java.util.HashSet<>(ids).size()!=ids.size()
                || !new java.util.HashSet<>(ids).equals(new java.util.HashSet<>(existing)))
            throw new BusinessException("角色列表已变化或排序无效，请刷新后重试");
        for(int i=0;i<ids.size();i++)mapper.saveDisplayOrder(ids.get(i),i);
    }

    @Transactional
    public void transfer(Long sourceId,Long targetId,boolean deleteSource) {
        transfer(sourceId,targetId,deleteSource,mapper.members(sourceId).stream().map(RoleMapper.Member::id).toList());
    }
    public List<RoleMapper.Member> members(Long roleId) { detail(roleId);return mapper.members(roleId); }

    @Transactional
    public void transfer(Long sourceId,Long targetId,boolean deleteSource,List<Long> employeeIds) {
        var login=com.crm.auth.LoginContext.get();
        if (login==null || auth.isSuperAdmin(login.getEmployeeId())==0) throw new BusinessException("仅系统管理员可迁移角色人员");
        mapper.lockRoles();
        var source=detail(sourceId);
        var target=detail(targetId);
        if (sourceId.equals(targetId)) throw new BusinessException("请选择其他目标角色");
        if ("ROLE_ADMIN".equals(source.getCode())) throw new BusinessException("系统管理员角色不能批量迁移或删除");
        if (!"启用".equals(target.getStatus())) throw new BusinessException("目标角色必须启用");
        if (employeeIds==null || employeeIds.isEmpty()) throw new BusinessException("请勾选需要迁移的人员");
        var members=mapper.members(sourceId).stream().map(RoleMapper.Member::id).toList();
        var selected=employeeIds.stream().distinct().sorted().toList();
        if (!members.containsAll(selected)) throw new BusinessException("所选人员已不属于原角色，请刷新");
        if (deleteSource && selected.size()!=members.size()) throw new BusinessException("原角色仍有未选人员，不能删除");
        for (Long employeeId:selected) {
            mapper.addEmployee(employeeId,targetId);
            mapper.removeEmployee(employeeId,sourceId);
        }
        if (deleteSource) { mapper.deletePermissions(sourceId); mapper.delete(sourceId); }
    }

    public List<Role> list() {
        List<Role> roles = mapper.findAll();
        roles.forEach(r -> r.setPermissionIds(mapper.findPermissionIdsByRoleId(r.getId())));
        return roles;
    }

    public Role detail(Long id) {
        Role r = mapper.findById(id);
        if (r == null) throw new BusinessException("角色不存在");
        r.setPermissionIds(mapper.findPermissionIdsByRoleId(id));
        return r;
    }

    @Transactional
    public Role create(RoleRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? "ROLE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase()
                : request.code().trim();
        if (mapper.countByCode(code) > 0) {
            throw new BusinessException("角色编码已存在");
        }

        Role role = new Role();
        role.setName(request.name().trim());
        role.setCode(code);
        role.setDesc(request.desc());
        role.setStatusValue(request.status() == null ? 1 : request.status());
        mapper.insert(role);

        savePermissions(role.getId(), request.permissionIds());
        return detail(role.getId());
    }

    @Transactional
    public Role update(Long id, RoleRequest request) {
        var old=detail(id);
        if ("ROLE_ADMIN".equals(old.getCode()) && (!"系统管理员".equals(request.name()) || Integer.valueOf(0).equals(request.status())))
            throw new BusinessException("系统管理员角色不能改名或停用");
        Role role = new Role();
        role.setId(id);
        mapper.findById(id);
        role.setName(request.name().trim());
        role.setDesc(request.desc());
        role.setStatusValue(request.status() == null ? 1 : request.status());
        mapper.update(role);

        if (request.permissionIds()!=null) {
            mapper.deletePermissions(id);
            savePermissions(id, request.permissionIds());
        }
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        if ("ROLE_ADMIN".equals(detail(id).getCode())) throw new BusinessException("系统管理员角色不能删除");
        if (mapper.countEmployees(id) > 0) {
            throw new BusinessException("该角色下仍有员工，请先移除关联员工");
        }
        mapper.deletePermissions(id);
        mapper.delete(id);
    }

    // 仅更新角色权限（不动名称/描述/状态）
    @Transactional
    public Role updatePermissions(Long id, List<Long> permissionIds) {
        Role r = mapper.findById(id);
        if (r == null) throw new BusinessException("角色不存在");
        mapper.deletePermissions(id);
        savePermissions(id, permissionIds);
        return detail(id);
    }

    private void savePermissions(Long roleId, List<Long> permissionIds) {
        if (permissionIds != null) {
            permissionIds.stream().distinct().forEach(pid -> mapper.insertPermission(roleId, pid));
        }
    }

    // 权限树：按 parent_id 组装
    public List<PermissionNode> permissionTree() {
        List<PermissionNode> all = mapper.findAllPermissions();
        var byId = new LinkedHashMap<Long, PermissionNode>();
        all.forEach(p -> {
            p.setChildren(new ArrayList<>());
            byId.put(p.getId(), p);
        });
        List<PermissionNode> roots = new ArrayList<>();
        for (PermissionNode p : all) {
            if (p.getParentId() == null) {
                roots.add(p);
            } else {
                PermissionNode parent = byId.get(p.getParentId());
                if (parent != null) {
                    parent.getChildren().add(p);
                } else {
                    roots.add(p);
                }
            }
        }
        return roots;
    }

    // ============ 菜单管理 ============
    @Transactional
    public void updateMenu(Long id, MenuUpdateRequest request) {
        mapper.lockPermissionIds();
        var cur=mapper.findMenuSort(id);
        if(cur==null) throw new BusinessException("权限不存在");
        mapper.updateMenu(id,request.name().trim(),emptyToNull(request.icon()),cur.getSortOrder(),request.status());
        reorderMenu(id,cur.getParentId(),request.sortOrder()==null ? cur.getSortOrder() : request.sortOrder());
    }

    private void reorderMenu(Long id,Long parentId,Integer position) {
        var ids=new java.util.ArrayList<>(mapper.findSiblingIds(parentId));
        ids.remove(id);
        if(id!=null) ids.add(Math.max(0,Math.min(position==null ? ids.size() : position,ids.size())),id);
        for(int i=0;i<ids.size();i++) mapper.updateSortOrder(ids.get(i),i);
    }

    // ============ 权限增删（支持多级） ============
    @Transactional
    public PermissionNode createPermission(PermissionCreateRequest request) {
        mapper.lockPermissionIds();
        String name = request.name() == null || request.name().isBlank() ? null : request.name().trim();
        if (name == null) throw new BusinessException("权限名称不能为空");
        String code = request.code() == null || request.code().isBlank() ? null : request.code().trim();
        if (code == null) throw new BusinessException("权限编码不能为空");
        if (mapper.countPermissionByCode(code) > 0) throw new BusinessException("权限编码已存在：" + code);

        // 校验父级存在（若指定）
        if (request.parentId() != null) {
            PermissionNode parent = mapper.findByIdNode(request.parentId());
            if (parent == null) throw new BusinessException("父级权限不存在");
        }

        PermissionNode node = new PermissionNode();
        node.setParentId(request.parentId());
        node.setName(name);
        node.setCode(code);
        node.setIcon(emptyToNull(request.icon()));
        node.setType(request.type() == null ? 2 : request.type());
        int sort = request.sortOrder() == null ? mapper.countChildren(request.parentId()) : request.sortOrder();
        node.setSortOrder(sort);
        node.setStatus(request.status() == null ? 1 : request.status());

        mapper.insertPermissionNode(node);
        reorderMenu(node.getId(),node.getParentId(),sort);
        return mapper.findByIdNode(node.getId());
    }

    @Transactional
    public void deletePermission(Long id) {
        mapper.lockPermissionIds();
        var current=mapper.findMenuSort(id);
        if(current==null) throw new BusinessException("权限不存在");
        if (mapper.countChildren(id) > 0) throw new BusinessException("该权限下存在下级权限，请先删除下级");
        mapper.deletePermissionRoles(id);
        mapper.deletePermissionNode(id);
        reorderMenu(null,current.getParentId(),null);
    }

    // ============ 主题配置 ============
    public ThemeConfig getThemeConfig() {
        ThemeConfig config = mapper.findThemeConfig();
        if (config == null) {
            config = new ThemeConfig();
            config.setId(1L);
            config.setPrimaryColor("#409eff");
            config.setSidebarBg("#0d1b2a");
            config.setSidebarText("#8ba3c0");
            config.setLogoText("慕安 CRM");
            config.setFontSize("14");
        }
        return config;
    }

    @Transactional
    public ThemeConfig updateThemeConfig(ThemeConfig request) {
        mapper.updateThemeConfig(request);
        return getThemeConfig();
    }

    private String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
