package com.crm.order;

import java.math.BigDecimal;

public record ContractRequest(
        @jakarta.validation.constraints.NotBlank(message="合同编号不能为空") String no,
        Long customerId,
        String customerName,
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin(value="0",message="合同金额不能为负数") BigDecimal amount,
        String status,
        String signDate,
        Long ownerId,
        String ownerName
) {}
