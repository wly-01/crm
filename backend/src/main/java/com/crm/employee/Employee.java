package com.crm.employee;

import lombok.Data;

import java.util.List;

@Data
public class Employee {
    private Long id;
    private String employeeNo;
    private String name;
    private Long departmentId;
    private String department;
    private String position;
    private String phone;
    private String email;
    private String wechat;
    private String birth;
    private String gender;
    private String remark;
    private String status;          // 在职/离职
    private Integer accountStatus;  // 1正常 0禁用
    private String createTime;
    private List<RoleBrief> roles;  // 员工拥有的角色
}
