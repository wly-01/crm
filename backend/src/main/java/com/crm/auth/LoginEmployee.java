package com.crm.auth;

import lombok.Data;

@Data
public class LoginEmployee {
    private String avatar;
    private String remark;
    private Long id;
    private String employeeNo;
    private String username;
    private String passwordHash;
    private String name;
    private Integer status;
    private Integer employmentStatus;
    private String department;
    private String position;
    private String phone;
    private String email;
    private String wechat;
    private String gender;
    private String birth;
}
