package com.crm.order;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class Contract {
    private Long id;
    private String approvalStatus;
    private String no;
    private Long customerId;
    private String customer;
    private BigDecimal amount;
    private String status;
    private String signDate;
    private Long ownerId;
    private String owner;
    private String createTime;
}
