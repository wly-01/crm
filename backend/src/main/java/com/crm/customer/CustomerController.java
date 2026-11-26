package com.crm.customer;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService service;

    @GetMapping
    public ApiResponse<List<Customer>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String level) {
        return ApiResponse.ok(service.list(keyword, level));
    }

    @GetMapping("/industries") public ApiResponse<List<String>> industries(){return ApiResponse.ok(service.industries());}

    @GetMapping("/pool")
    public ApiResponse<List<Customer>> pool(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.pool(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<Customer> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Customer> create(@Valid @RequestBody CustomerRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Customer> update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/claim")
    public ApiResponse<Customer> claim(@PathVariable Long id) {
        return ApiResponse.ok(service.claim(id));
    }

    @PostMapping("/{id}/to-pool")
    public ApiResponse<Customer> toPool(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(service.toPool(id, body.get("reason")));
    }
}
