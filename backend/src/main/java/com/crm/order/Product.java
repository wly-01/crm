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
    private String status;
}
