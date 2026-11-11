package com.crm.opportunity;

import java.math.BigDecimal;

public record OpportunityRequest(
        String name,
        Long customerId,
        String customerName,
        String stage,
        BigDecimal amount,
        Integer probability,
        Long ownerId,
        String ownerName,
        String expectTime
) {}
