package com.crm.role;

// 权限创建请求（新建目录/菜单/按钮权限，可挂到任意父级下形成多级）
public record PermissionCreateRequest(
        Long parentId,      // 父级权限 id，null 表示一级目录
        String name,
        String code,
        String icon,
        Integer type,       // 1目录 2菜单 3按钮
        Integer sortOrder,
        Integer status      // 1启用 0停用
) {}
