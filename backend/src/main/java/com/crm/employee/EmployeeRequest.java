package com.crm.employee;

import jakarta.validation.constraints.*;

import java.util.List;

public record EmployeeRequest(
        @NotBlank(message = "员工姓名不能为空") @Size(max = 100, message = "姓名不能超过100字") String name,
        String employeeNo,                                  // 为空时后端生成
        @Size(max = 32, message = "手机号不能超过32位") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 254, message = "邮箱不能超过254字") String email,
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
