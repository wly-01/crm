package com.crm.role;

import jakarta.validation.constraints.*;

import java.util.List;

public record RoleRequest(
        @NotBlank(message = "角色名称不能为空") @Size(max = 100, message = "角色名称不能超过100字") String name,
        String code,
        @Size(max = 500, message = "角色描述不能超过500字") String desc,
        Integer status,                                   // 1启用 0停用
        List<Long> permissionIds                          // 角色权限 ID 列表
) {}
