package com.crm.department;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class Department {
    private Long id;
    private Long parentId;
    private String name;
    private String manager;
    private Long managerId;
    private Long memberCount;
    private String createTime;
    private String code;
    private Integer sortOrder;
    private Integer status;
    private List<Department> children = new ArrayList<>();
}
