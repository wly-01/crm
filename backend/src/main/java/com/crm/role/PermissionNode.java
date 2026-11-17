package com.crm.role;

import lombok.Data;

import java.util.List;

// 权限树节点
@Data
public class PermissionNode {
    private Long id;
    private Long parentId;
    private String name;
    private String code;
    private String icon;
    private Integer type;
    private Integer sortOrder;
    private Integer status;
    private List<PermissionNode> children;
}
