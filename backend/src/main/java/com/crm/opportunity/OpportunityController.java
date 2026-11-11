package com.crm.opportunity;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/opportunities")
@RequiredArgsConstructor
public class OpportunityController {
    private final OpportunityService service;

    @GetMapping
    public ApiResponse<List<Opportunity>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String stage) {
        return ApiResponse.ok(service.list(keyword, stage));
    }

    @GetMapping("/stats")
    public ApiResponse<List<StageStat>> stats() {
        return ApiResponse.ok(service.stageStats());
    }

    @GetMapping("/{id}")
    public ApiResponse<Opportunity> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Opportunity> create(@Valid @RequestBody OpportunityRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Opportunity> update(@PathVariable Long id, @Valid @RequestBody OpportunityRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }
}
