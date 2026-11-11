package com.crm.customer;

import lombok.Data;

@Data
public class Contact {
    private Long id;
    private Long customerId;
    private String customer;
    private String name;
    private String position;
    private String phone;
    private String email;
    private Integer isMain;
}
