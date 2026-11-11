package com.crm.customer;

public record ContactRequest(
        Long customerId,
        String name,
        String position,
        String phone,
        String email,
        Integer isMain
) {}
