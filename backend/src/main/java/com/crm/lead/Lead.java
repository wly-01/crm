package com.crm.lead;

import lombok.Data;

@Data
public class Lead {
    private Long id;
    private String name;
    private String company;
    private String contact;
    private String source;
    private String status;
    private Long ownerId;
    private String ownerName;
    private String ownerEmployeeNo;
    private Integer inPool;
    private String enterPoolTime;
    private String poolReason;
    private String remark;
    private String createTime;
}
