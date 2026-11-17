package com.crm.order;

public record ProductUnitRequest(
        @jakarta.validation.constraints.NotBlank(message = "单位名称不能为空") @jakarta.validation.constraints.Size(max=50) String name,
        @jakarta.validation.constraints.Size(max=64) String code,
        @jakarta.validation.constraints.Min(1) Integer sortOrder,
        @jakarta.validation.constraints.Pattern(regexp="启用|停用") String status,
        @jakarta.validation.constraints.Size(max=500) String remark
) {}
