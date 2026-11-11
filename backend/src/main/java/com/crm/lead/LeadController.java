package com.crm.lead;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leads")
@RequiredArgsConstructor
public class LeadController {
    private final LeadService service;

    @GetMapping
    public ApiResponse<List<Lead>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.list(keyword, source, status));
    }

    @GetMapping("/pool")
    public ApiResponse<List<Lead>> pool(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.pool(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<Lead> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Lead> create(@Valid @RequestBody LeadRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Lead> update(@PathVariable Long id, @Valid @RequestBody LeadRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/claim")
    public ApiResponse<Lead> claim(@PathVariable Long id) {
        return ApiResponse.ok(service.claim(id));
    }

    @PostMapping("/{id}/to-pool")
    public ApiResponse<Lead> toPool(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(service.toPool(id, body.get("reason")));
    }
}
