package com.crm.approval;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
public class ApprovalController {
    private final ApprovalService service;

    @GetMapping
    public ApiResponse<List<Approval>> list(@RequestParam(required = false) String tab) {
        return ApiResponse.ok(service.list(tab));
    }

    @GetMapping("/{id}")
    public ApiResponse<Approval> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Approval> create(@Valid @RequestBody ApprovalRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<Approval> approve(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return ApiResponse.ok(service.approve(id, Boolean.TRUE.equals(body.get("pass"))));
    }
}
