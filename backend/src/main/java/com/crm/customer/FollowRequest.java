package com.crm.customer;

public record FollowRequest(
        Long customerId,
        String method,
        String content
) {}
