package com.crm.customer;

import lombok.Data;

@Data
public class Follow {
    private Long id;
    private Long customerId;
    private String customer;
    private String method;
    private String content;
    private String owner;
    private String time;
}
