package com.crm.employee;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService service;

    public record PasswordReset(String password, String reason) {}
    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @RequestBody PasswordReset request) {
        service.resetPassword(id, request.password(), request.reason());
        return ApiResponse.ok(null);
    }

    @GetMapping
    public ApiResponse<List<Employee>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/page")
    public ApiResponse<EmployeeService.Page> page(@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="10") int pageSize,
            @RequestParam(defaultValue="") String keyword,
            @RequestParam(required=false) Long departmentId) {
        return ApiResponse.ok(service.page(page, pageSize, keyword, departmentId));
    }

    @GetMapping("/{id}")
    public ApiResponse<Employee> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Employee> create(@Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Employee> update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }
}
