package com.crm.department;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {
    private final DepartmentService service;
    @GetMapping("/{id}/manager")
    public ApiResponse<DepartmentMapper.ManagerInfo> manager(@PathVariable Long id) {
        return ApiResponse.ok(service.managerInfo(id));
    }

    @GetMapping
    public ApiResponse<List<Department>> tree(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(service.tree(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<Department> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Department> create(@Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Department> update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }
}
