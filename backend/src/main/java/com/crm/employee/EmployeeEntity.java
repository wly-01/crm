package com.crm.employee;

import lombok.Data;

// 用于插入/更新的实体，包含 Mapper 需要的全部列
@Data
public class EmployeeEntity {
    private Long id;
    private String employeeNo;
    private String username;
    private String passwordHash;
    private String name;
    private Long departmentId;
    private String mobile;
    private String email;
    private String position;
    private String wechat;
    private String birth;
    private String gender;
    private String remark;
    private Integer accountStatus;
}
