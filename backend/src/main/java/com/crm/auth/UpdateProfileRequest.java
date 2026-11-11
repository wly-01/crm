package com.crm.auth;

import jakarta.validation.constraints.Size;

// 个人信息更新（不涉及部门/角色）
public record UpdateProfileRequest(
        @Size(max = 100, message = "姓名不能超过100字") String name,
        @Size(max = 32, message = "手机号不能超过32位") String phone,
        @Size(max = 254, message = "邮箱不能超过254字") String email,
        @Size(max = 100, message = "微信不能超过100字") String wechat,
        String gender,
        String birth,
        @Size(max = 100, message = "职务不能超过100字") String position
) {}
