package com.crm.account;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/sales-orders")
public class AccountController {
 private final AccountService service;
 @GetMapping("/accounts") public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
 @GetMapping("/accounts/summary") public ApiResponse<?> summary(@RequestParam(defaultValue="month") String period){return ApiResponse.ok(service.summary(period));}
 @GetMapping("/{id}/account") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping("/{id}/account/receipts") public ApiResponse<?> receive(@PathVariable Long id,@RequestBody AccountService.Receipt r){service.receive(id,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/account/receipts/{receiptId}/void") public ApiResponse<?> cancel(@PathVariable Long id,@PathVariable Long receiptId,@RequestBody AccountService.Reason r){service.voidReceipt(id,receiptId,r);return ApiResponse.ok(null);}
 @PutMapping("/{id}/account/due") public ApiResponse<?> due(@PathVariable Long id,@RequestBody AccountService.Due r){service.due(id,r);return ApiResponse.ok(null);}
}
