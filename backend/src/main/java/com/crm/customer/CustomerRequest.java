package com.crm.customer;

public record CustomerRequest(
        String name,
        String industry,
        String level,
        String contact,
        String phone,
        Long ownerId,
        String ownerName,
        String remark
) {}
