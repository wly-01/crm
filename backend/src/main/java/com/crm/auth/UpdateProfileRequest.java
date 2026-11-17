package com.crm.auth;

import jakarta.validation.constraints.Size;

// 个人信息更新（不涉及部门/角色）
public record UpdateProfileRequest(
        @jakarta.validation.constraints.NotBlank(message="姓名不能为空") @Size(max = 100, message = "姓名不能超过100字") String name,
        @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Pattern(regexp="1[3-9]\\d{9}",message="请输入正确手机号") String phone,
        @jakarta.validation.constraints.Email(message="邮箱格式不正确") @Size(max = 254, message = "邮箱不能超过254字") String email,
        @Size(max = 100, message = "微信不能超过100字") String wechat,
        String gender,
        String birth,
        @Size(max = 1000, message = "备注不能超过1000字") String remark,
        @Size(max=500000,message="裁剪后的头像过大") String avatar
) {}
