package com.crm.approval;

import lombok.Data;

@Data
public class Approval {
    private Long id;
    private String type;
    private String title;
    private String applicant;
    private String status;
    private String applyTime;
}
