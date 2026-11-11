package com.crm.auth;

import lombok.Data;

@Data
public class LoginUser {
    private Long employeeId;
    private String employeeNo;
    private String name;
}
