package com.crm.quotation;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/quotations")
public class QuotationController {
 private final QuotationService service;
 @GetMapping public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
 @GetMapping("/page") public ApiResponse<?> page(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="15") int pageSize,@RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="") String tab){return ApiResponse.ok(service.page(page,pageSize,keyword,status,tab));}
 @GetMapping("/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping public ApiResponse<?> create(@RequestBody QuotationService.Request r){return ApiResponse.ok(service.save(null,r));}
 @PutMapping("/{id}") public ApiResponse<?> edit(@PathVariable Long id,@RequestBody QuotationService.Request r){return ApiResponse.ok(service.save(id,r));}
 @PostMapping("/{id}/submit") public ApiResponse<?> submit(@PathVariable Long id,@RequestBody QuotationService.Action r){return ApiResponse.ok(service.submit(id,r));}
 @PostMapping("/{id}/review") public ApiResponse<?> review(@PathVariable Long id,@RequestBody QuotationService.Decision r){return ApiResponse.ok(service.review(id,r));}
 @GetMapping("/{id}/transfer-options") public ApiResponse<?> transferOptions(@PathVariable Long id){return ApiResponse.ok(service.transferOptions(id));}
 @PostMapping("/{id}/transfer") public ApiResponse<?> transfer(@PathVariable Long id,@RequestBody QuotationService.Transfer r){return ApiResponse.ok(service.transfer(id,r));}
 @PostMapping("/{id}/withdraw") public ApiResponse<?> withdraw(@PathVariable Long id,@RequestBody QuotationService.Action r){return ApiResponse.ok(service.withdraw(id,r));}
 @PostMapping("/{id}/customer-decision") public ApiResponse<?> customer(@PathVariable Long id,@RequestBody QuotationService.CustomerDecision r){return ApiResponse.ok(service.customerDecision(id,r));}
 @PostMapping("/{id}/convert") public ApiResponse<?> convert(@PathVariable Long id,@RequestBody QuotationService.Action r){return ApiResponse.ok(service.convert(id,r));}
}
