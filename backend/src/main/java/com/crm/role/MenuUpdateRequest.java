package com.crm.role;

// 菜单项更新请求（修改名称/图标/排序/启停用）
public record MenuUpdateRequest(
        String name,
        String icon,
        Integer sortOrder,
        Integer status       // 1启用 0停用
) {}
