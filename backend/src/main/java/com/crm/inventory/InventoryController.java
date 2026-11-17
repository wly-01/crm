package com.crm.inventory;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequiredArgsConstructor @RequestMapping("/api")
public class InventoryController {
 private final InventoryService service;
 @GetMapping("/inventory") public ApiResponse<?> products(){return ApiResponse.ok(Map.of("products",service.products(),"canStock",service.canStock()));}
 @GetMapping("/inventory/{id}/logs") public ApiResponse<?> logs(@PathVariable Long id){return ApiResponse.ok(service.logs(id));}
 @PostMapping("/inventory/{id}/change") public ApiResponse<?> change(@PathVariable Long id,@RequestBody InventoryService.Change r){service.change(id,r);return ApiResponse.ok(null);}
 @PostMapping("/sales-orders/{id}/shipments") public ApiResponse<?> ship(@PathVariable Long id,@RequestBody InventoryService.Shipment r){service.ship(id,r);return ApiResponse.ok(null);}
 @PostMapping("/sales-orders/{id}/shipments/{shipmentId}/receive") public ApiResponse<?> receive(@PathVariable Long id,@PathVariable Long shipmentId){service.receive(id,shipmentId);return ApiResponse.ok(null);}
}
