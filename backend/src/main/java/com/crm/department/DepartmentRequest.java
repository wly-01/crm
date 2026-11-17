package com.crm.department;

import jakarta.validation.constraints.*;

public record DepartmentRequest(
        @PositiveOrZero(message = "上级部门ID不能为负数") Long parentId,
        @NotBlank(message = "部门名称不能为空") @Size(max = 100, message = "部门名称不能超过100字") String name,
        @Size(max = 100, message = "负责人姓名不能超过100字") String manager,
        @Positive Long managerId
) {
    public DepartmentRequest(Long parentId,String name,String manager) { this(parentId,name,manager,null); }
}
