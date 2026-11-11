package com.crm.order;

import java.math.BigDecimal;

public record ProductRequest(
        String name,
        String category,
        String code,
        BigDecimal price,
        String unit,
        String status
) {}
