package com.crm.pricing;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import lombok.Data;

public final class PricingModels {
 @Data public static class Promotion {
  private Long id; private String name,type,audience="ALL",benefitCode;
  private List<Long> customerIds=new ArrayList<>(),productIds=new ArrayList<>();
  private List<String> categories=new ArrayList<>();
  private BigDecimal rate,thresholdAmount,reduction,specialPrice;
  private LocalDateTime startsAt,endsAt; private boolean stackable,enabled=true;
 }
 @Data public static class Bundle {
  private Long id; private String name; private BigDecimal price;
  private List<Line> items=new ArrayList<>(); private boolean enabled=true;
 }
 public record Line(Long productId,Integer quantity) {}
 public record BundleLine(Long bundleId,Integer quantity) {}
 public record OrderRequest(Long customerId,List<Line> items,List<BundleLine> bundles,List<Long> promotionIds,BigDecimal manualAmount,String reason,Long contractId,java.time.LocalDate orderDate,Long quotationId) {
  public OrderRequest(Long customerId,List<Line> items,List<BundleLine> bundles,List<Long> promotionIds,BigDecimal manualAmount,String reason,Long contractId,java.time.LocalDate orderDate){this(customerId,items,bundles,promotionIds,manualAmount,reason,contractId,orderDate,null);}
  public OrderRequest(Long customerId,List<Line> items,List<BundleLine> bundles,List<Long> promotionIds,BigDecimal manualAmount,String reason,Long contractId){this(customerId,items,bundles,promotionIds,manualAmount,reason,contractId,null);}
  public OrderRequest(Long customerId,List<Line> items,List<BundleLine> bundles,List<Long> promotionIds,BigDecimal manualAmount,String reason){this(customerId,items,bundles,promotionIds,manualAmount,reason,null,null);}
 }
 @Data public static class Item {
  private Long productId; private String productName,unit,bundleName;
  private int quantity; private BigDecimal originalPrice,dealPrice,originalAmount,payableAmount,discountAmount;
 }
 @Data public static class Quote {
  private List<Item> items=new ArrayList<>();
  private List<Map<String,Object>> discounts=new ArrayList<>();
  private BigDecimal originalAmount,discountAmount,payableAmount;
 }
}
