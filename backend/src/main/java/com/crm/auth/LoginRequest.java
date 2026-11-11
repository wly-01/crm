package com.crm.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "员工编号不能为空") String employeeNo,
        @NotBlank(message = "密码不能为空") String password
) {}
