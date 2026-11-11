package com.crm.role;

import lombok.Data;

import java.util.List;

@Data
public class Role {
    private Long id;
    private String name;
    private String code;
    private String desc;
    private String status;       // 启用/停用
    private Integer statusValue; // 1启用 0停用
    private Long memberCount;
    private String createTime;
    private List<Long> permissionIds;  // 角色拥有的权限 ID
}
