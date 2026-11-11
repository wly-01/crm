package com.crm.role;

import java.util.List;

// 批量更新角色权限的请求体（只改权限，不动名称/描述/状态）
public record PermissionUpdateRequest(
        List<Long> permissionIds
) {}
