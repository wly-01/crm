package com.crm.employee;

import jakarta.validation.constraints.*;

import java.util.List;

public record EmployeeRequest(
        @NotBlank(message = "员工姓名不能为空") @Size(max = 100, message = "姓名不能超过100字") String name,
        String employeeNo,                                  // 为空时后端生成
        @com.crm.common.validation.EmployeePhone String phone,
        @com.crm.common.validation.EmployeeEmail String email,
        @Size(max = 100, message = "职务不能超过100字") String position,
        @Size(max = 100, message = "微信不能超过100字") String wechat,
        String birth,
        String gender,
        @Size(max = 1000, message = "备注不能超过1000字") String remark,
        Long departmentId,
        @NotEmpty(message = "请至少选择一个角色") List<Long> roleIds,
        Integer accountStatus,                              // 1正常 0禁用，默认1
        String password                                     // 新增时必填，编辑时留空表示不修改
) {}
