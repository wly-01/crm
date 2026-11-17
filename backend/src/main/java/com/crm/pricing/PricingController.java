package com.crm.pricing;
import com.crm.common.ApiResponse;
import com.crm.pricing.PricingModels.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.math.BigDecimal;
@RestController @RequiredArgsConstructor @RequestMapping("/api")
public class PricingController {
 private final PricingService service;
 private final com.crm.inventory.InventoryService inventory;
 private final com.crm.order.OrderMapper products;
 @GetMapping("/pricing/products") public ApiResponse<?> products(){return ApiResponse.ok(products.findAllProducts().stream().filter(p->"在售".equals(p.getStatus())).toList());}
 @GetMapping("/pricing/access") public ApiResponse<?> access(){return ApiResponse.ok(Map.of("manage",service.manage(),"order",service.canOrder(),"ship",inventory.canShip(),"admin",service.isAdmin()));}
 @GetMapping("/pricing/vip-benefits") public ApiResponse<?> vipBenefits(){return ApiResponse.ok(service.vipBenefits());}
 @GetMapping("/pricing/promotions") public ApiResponse<?> promotions(){return ApiResponse.ok(service.promotions());}
 @PostMapping("/pricing/promotions") public ApiResponse<?> create(@RequestBody Promotion p){service.savePromotion(null,p);return ApiResponse.ok(null);}
 @PutMapping("/pricing/promotions/{id}") public ApiResponse<?> update(@PathVariable Long id,@RequestBody Promotion p){service.savePromotion(id,p);return ApiResponse.ok(null);}
 @DeleteMapping("/pricing/promotions/{id}") public ApiResponse<?> delete(@PathVariable Long id){service.deletePromotion(id);return ApiResponse.ok(null);}
 @GetMapping("/pricing/bundles") public ApiResponse<?> bundles(){return ApiResponse.ok(service.bundles());}
 @PostMapping("/pricing/bundles") public ApiResponse<?> bundle(@RequestBody Bundle b){service.saveBundle(null,b);return ApiResponse.ok(null);}
 @PutMapping("/pricing/bundles/{id}") public ApiResponse<?> bundle(@PathVariable Long id,@RequestBody Bundle b){service.saveBundle(id,b);return ApiResponse.ok(null);}
 @DeleteMapping("/pricing/bundles/{id}") public ApiResponse<?> deleteBundle(@PathVariable Long id){service.deleteBundle(id);return ApiResponse.ok(null);}
 @GetMapping("/pricing/customers") public ApiResponse<?> customers(){return ApiResponse.ok(service.customers());}
 public record VipRequest(boolean vip) {}
 @PutMapping("/pricing/customers/{id}/vip") public ApiResponse<?> vip(@PathVariable Long id,@RequestBody VipRequest r){service.vip(id,r.vip());return ApiResponse.ok(null);}
 @PostMapping("/sales-orders/quote") public ApiResponse<?> quote(@RequestBody OrderRequest r){return ApiResponse.ok(service.quote(r));}
 @PostMapping("/sales-orders/options") public ApiResponse<?> options(@RequestBody OrderRequest r){return ApiResponse.ok(service.options(r));}
 @GetMapping("/sales-orders") public ApiResponse<?> orders(){return ApiResponse.ok(service.orders());}
 @GetMapping("/sales-orders/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping("/sales-orders") public ApiResponse<?> order(@RequestBody OrderRequest r){return ApiResponse.ok(service.save(null,r));}
 @PutMapping("/sales-orders/{id}") public ApiResponse<?> order(@PathVariable Long id,@RequestBody OrderRequest r){return ApiResponse.ok(service.save(id,r));}
 @PostMapping("/sales-orders/{id}/confirm") public ApiResponse<?> confirm(@PathVariable Long id){return ApiResponse.ok(service.confirm(id));}
 public record Adjustment(BigDecimal amount,String reason) {}
 @PostMapping("/sales-orders/{id}/approval-preview") public ApiResponse<?> approvalPreview(@PathVariable Long id,@RequestBody Adjustment r){return ApiResponse.ok(service.previewForApproval(id,r.amount(),r.reason()));}
 @PostMapping("/sales-orders/{id}/adjust/preview") public ApiResponse<?> previewAdjustment(@PathVariable Long id,@RequestBody Adjustment r){return ApiResponse.ok(service.previewAdjustment(id,r.amount(),r.reason()));}
 @PostMapping("/sales-orders/{id}/adjust") public ApiResponse<?> adjust(@PathVariable Long id,@RequestBody Adjustment r){return ApiResponse.ok(service.adjust(id,r.amount(),r.reason()));}
 @PostMapping("/sales-orders/{id}/cancel") public ApiResponse<?> cancel(@PathVariable Long id){service.cancel(id);return ApiResponse.ok(null);}
}
