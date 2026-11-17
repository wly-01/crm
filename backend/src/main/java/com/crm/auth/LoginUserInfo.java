package com.crm.auth;

import java.util.List;

// 登录后返回的用户信息，字段与前端 userInfo 对齐
public record LoginUserInfo(
        Long id,
        String employeeNo,
        String name,
        String department,
        String position,
        String phone,
        String email,
        String wechat,
        String gender,
        String birth,
        List<String> roles,
        List<String> permissions,
        String avatar,
        String remark,
        List<String> roleCodes,
        boolean handoverOnly
) {}
