package com.crm.role;

import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {
    private final RoleService roleService;

    // 权限树
    @GetMapping("/tree")
    public ApiResponse<List<PermissionNode>> tree() {
        return ApiResponse.ok(roleService.permissionTree());
    }

    // 新建权限（可挂到任意父级，支持多级）
    @PostMapping
    public ApiResponse<PermissionNode> create(@RequestBody PermissionCreateRequest request) {
        return ApiResponse.ok(roleService.createPermission(request));
    }

    // 删除权限
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        roleService.deletePermission(id);
        return ApiResponse.ok(null);
    }
}
