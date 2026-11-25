package com.crm.auth;

import jakarta.validation.constraints.Size;

// 个人信息更新（不涉及部门/角色）
public record UpdateProfileRequest(
        @jakarta.validation.constraints.NotBlank(message="姓名不能为空") @Size(max = 100, message = "姓名不能超过100字") String name,
        @com.crm.common.validation.EmployeePhone String phone,
        @com.crm.common.validation.EmployeeEmail String email,
        @Size(max = 100, message = "微信不能超过100字") String wechat,
        String gender,
        String birth,
        @Size(max = 1000, message = "备注不能超过1000字") String remark,
        @Size(max=500000,message="裁剪后的头像过大") String avatar
) {}
