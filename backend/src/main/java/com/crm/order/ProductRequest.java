package com.crm.order;

import java.math.BigDecimal;

public record ProductRequest(
        @jakarta.validation.constraints.NotBlank(message="产品名称不能为空") String name,
        @jakarta.validation.constraints.Size(max=100) String category,
        @jakarta.validation.constraints.Size(max=64) String code,
        @jakarta.validation.constraints.NotNull(message="价格不能为空") @jakarta.validation.constraints.DecimalMin(value="0",message="价格不能为负数") BigDecimal price,
        @jakarta.validation.constraints.Size(max=50) String unit,
        @jakarta.validation.constraints.Pattern(regexp="在售|下架") String status,
        @jakarta.validation.constraints.Min(value=0,message="库存不能为负数") Integer stock,
        String spec, String brand, String material, String color, String source, Integer sortOrder, String remark,
        com.fasterxml.jackson.databind.JsonNode attributes, com.fasterxml.jackson.databind.JsonNode packings
) {
    public ProductRequest(String name,String category,String code,BigDecimal price,String unit,String status,Integer stock) {
        this(name,category,code,price,unit,status,stock,null,null,null,null,null,null,null,null,null);
    }
}
