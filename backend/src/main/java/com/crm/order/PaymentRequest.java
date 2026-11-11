package com.crm.order;

import java.math.BigDecimal;

public record PaymentRequest(
        String contractNo,
        String customerName,
        BigDecimal total,
        BigDecimal received,
        String status,
        String dueDate
) {}
