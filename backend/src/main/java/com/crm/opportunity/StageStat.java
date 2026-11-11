package com.crm.opportunity;

import lombok.Data;

@Data
public class StageStat {
    private String name;
    private long count;
    private java.math.BigDecimal amount;
}
