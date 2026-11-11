package com.crm.approval;

public record ApprovalRequest(
        String type,
        String title,
        String applicant,
        String status
) {}
