package com.crm.auth;

import lombok.Data;

@Data
public class LoginUser {
    private boolean handoverOnly;
    private Long employeeId;
    private String employeeNo;
    private String name;
}
