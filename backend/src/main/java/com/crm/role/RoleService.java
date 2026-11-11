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
        Role role = new Role();
        role.setId(id);
        mapper.findById(id);
        role.setName(request.name().trim());
        role.setDesc(request.desc());
        role.setStatusValue(request.status() == null ? 1 : request.status());
        mapper.update(role);

        mapper.deletePermissions(id);
        savePermissions(id, request.permissionIds());
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        mapper.findById(id);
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
            permissionIds.forEach(pid -> mapper.insertPermission(roleId, pid));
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
}
