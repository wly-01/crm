package com.crm.order;

public record ProductCategoryRequest(
        @jakarta.validation.constraints.NotBlank(message = "分类名称不能为空") @jakarta.validation.constraints.Size(max=100) String name,
        @jakarta.validation.constraints.Size(max=64) String code,
        @jakarta.validation.constraints.Min(0) Integer sortOrder,
        @jakarta.validation.constraints.Pattern(regexp="启用|停用") String status,
        @jakarta.validation.constraints.Size(max=500) String remark,
        String parentCode, com.fasterxml.jackson.databind.JsonNode attributes
) {
    public ProductCategoryRequest(String name,String code,Integer sortOrder,String status,String remark) {
        this(name,code,sortOrder,status,remark,null,null);
    }
}
