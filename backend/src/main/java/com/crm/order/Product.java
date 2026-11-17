package com.crm.order;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class Product {
    private Long id;
    private String name;
    private String category;
    private String code;
    private BigDecimal price;
    private String unit;
    private Integer stock;
    private Integer reservedStock;
    private Integer safetyStock;
    private String status;
    private String spec, brand, material, color, source, remark;
    private Integer sortOrder;
    @com.fasterxml.jackson.annotation.JsonRawValue private String attributes;
    @com.fasterxml.jackson.annotation.JsonRawValue private String packings;
}
