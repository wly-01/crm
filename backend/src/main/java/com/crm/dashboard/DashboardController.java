package com.crm.dashboard;

import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;
    @GetMapping("/charts")
    public ApiResponse<?> charts(@RequestParam(defaultValue = "month") String period) {
        return ApiResponse.ok(service.charts(period));
    }
}
