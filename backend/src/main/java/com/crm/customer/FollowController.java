package com.crm.customer;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/follows")
@RequiredArgsConstructor
public class FollowController {
    private final FollowService service;

    @GetMapping
    public ApiResponse<List<Follow>> list(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.list(keyword));
    }

    @PostMapping
    public ApiResponse<Follow> create(@Valid @RequestBody FollowRequest request) {
        return ApiResponse.ok(service.create(request));
    }
}
