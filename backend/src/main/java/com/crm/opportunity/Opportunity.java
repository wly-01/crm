package com.crm.opportunity;

import lombok.Data;

@Data
public class Opportunity {
    private Long id;
    private String name;
    private Long customerId;
    private String customer;
    private String stage;
    private java.math.BigDecimal amount;
    private Integer probability;
    private Long ownerId;
    private String owner;
    private String expectTime;
    private String createTime;
}
