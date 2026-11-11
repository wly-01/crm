package com.crm.order;

import java.math.BigDecimal;

public record ContractRequest(
        String no,
        Long customerId,
        String customerName,
        BigDecimal amount,
        String status,
        String signDate,
        Long ownerId,
        String ownerName
) {}
