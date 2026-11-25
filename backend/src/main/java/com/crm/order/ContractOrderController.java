package com.crm.order;

import com.crm.common.ApiResponse;
import com.crm.pricing.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
public class ContractOrderController {
    private final ContractOrderService service;
    private final PricingService pricing;
    public record Link(Long contractId,String reason){}
    @GetMapping("/api/sales-orders/contract-options")
    public ApiResponse<?> options(@RequestParam Long customerId){return ApiResponse.ok(service.options(customerId));}
    @PutMapping("/api/sales-orders/{id}/contract")
    public ApiResponse<?> link(@PathVariable Long id,@RequestBody Link request){service.bind(id,request.contractId(),request.reason());return ApiResponse.ok(pricing.detail(id));}
    @GetMapping("/api/contracts/{id}/orders")
    public ApiResponse<?> overview(@PathVariable Long id){return ApiResponse.ok(service.overview(id));}
}
