package com.crm.employee;

public class EmployeeRole extends RoleBrief {
    private Long employeeId;
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
}
