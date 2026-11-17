package com.crm.customer;

public record CustomerRequest(
        @jakarta.validation.constraints.NotBlank(message="客户名称不能为空") String name,
        String industry,
        String level,
        String contact,
        String phone,
        Long ownerId,
        String ownerName,
        String remark
) {}
