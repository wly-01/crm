package com.crm.lead;

public record LeadRequest(
        String name,
        String company,
        String contact,
        String source,
        String status,
        Long ownerId,
        String ownerName,
        String remark
) {}
