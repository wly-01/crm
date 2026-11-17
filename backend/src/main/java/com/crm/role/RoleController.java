package com.crm.role;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {
    private final RoleService service;
    @PutMapping("/display-order")
    public ApiResponse<Void> reorder(@RequestBody List<Long> ids) {
        service.reorder(ids);
        return ApiResponse.ok(null);
    }
    public record TransferRequest(@jakarta.validation.constraints.NotNull Long targetRoleId, boolean deleteSource,
            @jakarta.validation.constraints.NotEmpty List<Long> employeeIds) {}
    @GetMapping("/{id}/members")
    public ApiResponse<List<RoleMapper.Member>> members(@PathVariable Long id) {return ApiResponse.ok(service.members(id));}
    @PostMapping("/{id}/transfer")
    public ApiResponse<Void> transfer(@PathVariable Long id,@Valid @RequestBody TransferRequest request) {
        service.transfer(id,request.targetRoleId(),request.deleteSource(),request.employeeIds());
        return ApiResponse.ok(null);
    }

    @GetMapping
    public ApiResponse<List<Role>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<Role> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Role> create(@Valid @RequestBody RoleRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Role> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    // 仅更新角色权限
    @PutMapping("/{id}/permissions")
    public ApiResponse<Role> updatePermissions(@PathVariable Long id, @RequestBody PermissionUpdateRequest request) {
        return ApiResponse.ok(service.updatePermissions(id, request.permissionIds()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }

    // 更新菜单项元数据（名称/图标/排序/启停用）
    @PutMapping("/menus/{id}")
    public ApiResponse<Void> updateMenu(@PathVariable Long id, @RequestBody MenuUpdateRequest request) {
        service.updateMenu(id, request);
        return ApiResponse.ok(null);
    }
}
