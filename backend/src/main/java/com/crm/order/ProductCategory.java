package com.crm.order;

import lombok.Data;

@Data
public class ProductCategory {
    private Long id;
    private String name;
    private String code;
    private Integer sortOrder;
    private String status;
    private String remark;
    private String parentCode;
    @com.fasterxml.jackson.annotation.JsonRawValue
    private String attributes;
}
