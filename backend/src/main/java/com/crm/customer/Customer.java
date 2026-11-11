package com.crm.customer;

import lombok.Data;

@Data
public class Customer {
    private Long id;
    private String name;
    private String industry;
    private String level;
    private String contact;
    private String phone;
    private Long ownerId;
    private String ownerName;
    private Integer inPool;
    private String enterPoolTime;
    private String poolReason;
    private String lastFollow;
    private String remark;
    private String createTime;
}
