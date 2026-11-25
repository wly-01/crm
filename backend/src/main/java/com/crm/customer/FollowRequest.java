package com.crm.customer;

public record FollowRequest(
        Long customerId,
        String method,
        String content,
        Long leadId,
        String contactPerson,
        java.time.LocalDateTime followTime,
        String result,
        java.time.LocalDateTime nextContactAt
) {
 public FollowRequest(Long customerId,String method,String content){this(customerId,method,content,null,null,null,null,null);}
}
