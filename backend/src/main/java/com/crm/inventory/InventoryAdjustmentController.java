package com.crm.inventory;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/inventory-adjustments")
public class InventoryAdjustmentController {
 private final InventoryAdjustmentService service;
 @GetMapping public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
 @GetMapping("/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping public ApiResponse<?> submit(@RequestBody InventoryAdjustmentService.Request r){return ApiResponse.ok(service.submit(r));}
 @PostMapping("/{id}/review") public ApiResponse<?> review(@PathVariable Long id,@RequestBody InventoryAdjustmentService.Decision r){return ApiResponse.ok(service.review(id,r));}
 public record Note(String reason){}
 @PostMapping("/{id}/withdraw") public ApiResponse<?> withdraw(@PathVariable Long id,@RequestBody Note r){service.withdraw(id,r.reason());return ApiResponse.ok(null);}
}
