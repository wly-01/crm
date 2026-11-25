package com.crm.pricing;
import com.crm.auth.*;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor
public class CustomerPriceController {
 private final CustomerPriceMapper db;private final DataScope scope;
 @GetMapping("/api/sales-orders/customer-prices") public ApiResponse<?> history(@RequestParam Long customerId){scope.requireCustomer(customerId,false);return ApiResponse.ok(db.history(customerId).stream().filter(r->scope.readOrder(scope.number(r.get("owner_id")))).toList());}
}
