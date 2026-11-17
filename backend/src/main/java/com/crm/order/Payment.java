package com.crm.order;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class Payment {
    private Long id;
    private Long linkedOrderId;
    private String contractNo;
    private String customer;
    private BigDecimal total;
    private BigDecimal received;
    private String status;
    private String dueDate;
    private String createTime;
}
