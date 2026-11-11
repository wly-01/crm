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
}
