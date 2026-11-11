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
    private Integer type;
    private Integer sortOrder;
    private List<PermissionNode> children;
}
