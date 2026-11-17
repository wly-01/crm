package com.crm.credit;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/credit")
public class CreditController {
 private final CreditService service;
 @GetMapping("/customers") public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
 @GetMapping("/customers/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PutMapping("/customers/{id}") public ApiResponse<?> save(@PathVariable Long id,@RequestBody CreditService.Policy r){return ApiResponse.ok(service.save(id,r));}
 @PostMapping("/orders/{id}/apply") public ApiResponse<?> apply(@PathVariable Long id,@RequestBody CreditService.Application r){return ApiResponse.ok(service.apply(id,r));}
}
