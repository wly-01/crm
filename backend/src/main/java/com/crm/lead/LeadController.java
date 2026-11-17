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
    public record BatchRequest(@jakarta.validation.constraints.NotEmpty List<@jakarta.validation.constraints.NotNull Long> leadIds,
            @jakarta.validation.constraints.NotNull Long employeeId) {}
    public record ClaimBatchRequest(@jakarta.validation.constraints.NotEmpty List<@jakarta.validation.constraints.NotNull Long> leadIds) {}
    @PostMapping("/pool/claim")
    public ApiResponse<Void> claimBatch(@Valid @RequestBody ClaimBatchRequest request) {
        service.batchClaim(request.leadIds());return ApiResponse.ok(null);
    }
    @GetMapping("/handover-targets")
    public ApiResponse<List<LeadMapper.Assignee>> handoverTargets() {return ApiResponse.ok(service.handoverTargets());}
    @PostMapping("/handover")
    public ApiResponse<Void> handover(@Valid @RequestBody BatchRequest request) {
        service.batchAssign(request.leadIds(),request.employeeId(),false);return ApiResponse.ok(null);
    }
    @PostMapping("/pool/assign")
    public ApiResponse<Void> assignPool(@Valid @RequestBody BatchRequest request) {
        service.batchAssign(request.leadIds(),request.employeeId(),true);return ApiResponse.ok(null);
    }
    @GetMapping("/assignees")
    public ApiResponse<List<LeadMapper.Assignee>> assignees() {
        return ApiResponse.ok(service.assignees());
    }
    @PostMapping("/{id}/convert")
    public ApiResponse<com.crm.customer.Customer> convert(@PathVariable Long id) {
        return ApiResponse.ok(service.convert(id));
    }
    public record AssignRequest(@jakarta.validation.constraints.NotNull Long employeeId) {}
    @PostMapping("/{id}/assign")
    public ApiResponse<Lead> assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        return ApiResponse.ok(service.assign(id,request.employeeId()));
    }

    @GetMapping
    public ApiResponse<List<Lead>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String owner) {
        return ApiResponse.ok(service.list(keyword, source, status, owner));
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
