package com.crm.returns;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/sales-orders/{orderId}/returns")
public class ReturnController {
 private final ReturnService service;
 @GetMapping public ApiResponse<?> detail(@PathVariable Long orderId){return ApiResponse.ok(service.detail(orderId));}
 @PostMapping("/preview") public ApiResponse<?> preview(@PathVariable Long orderId,@RequestBody ReturnService.Application r){return ApiResponse.ok(service.preview(orderId,r));}
 @PostMapping public ApiResponse<?> apply(@PathVariable Long orderId,@RequestBody ReturnService.Application r){service.apply(orderId,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/review") public ApiResponse<?> review(@PathVariable Long orderId,@PathVariable Long id,@RequestBody ReturnService.Review r){service.reviewClient(orderId,id,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/inspect") public ApiResponse<?> inspect(@PathVariable Long orderId,@PathVariable Long id,@RequestBody ReturnService.Inspection r){service.inspect(orderId,id,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/refund") public ApiResponse<?> refund(@PathVariable Long orderId,@PathVariable Long id,@RequestBody ReturnService.Refund r){service.refund(orderId,id,r);return ApiResponse.ok(null);}
 @GetMapping("/{id}/difference") public ApiResponse<?> difference(@PathVariable Long orderId,@PathVariable Long id){return ApiResponse.ok(service.differenceInfo(orderId,id));}
 @PostMapping("/{id}/difference") public ApiResponse<?> differenceRequest(@PathVariable Long orderId,@PathVariable Long id,@RequestBody ReturnService.DifferenceRequest r){service.requestDifference(orderId,id,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/difference-withdraw") public ApiResponse<?> differenceWithdraw(@PathVariable Long orderId,@PathVariable Long id,@RequestBody ReturnService.DifferenceRequest r){service.withdrawDifference(orderId,id,r.reason());return ApiResponse.ok(null);}
}
