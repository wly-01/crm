package com.crm.order;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;

    // ============ 产品 ============
    @GetMapping("/api/products")
    public ApiResponse<List<Product>> products(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return ApiResponse.ok(service.products(keyword, category));
    }

    @GetMapping("/api/products/{id}")
    public ApiResponse<Product> productDetail(@PathVariable Long id) {
        return ApiResponse.ok(service.productDetail(id));
    }

    @PostMapping("/api/products")
    public ApiResponse<Product> createProduct(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok(service.createProduct(request));
    }

    @PutMapping("/api/products/{id}")
    public ApiResponse<Product> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok(service.updateProduct(id, request));
    }

    @DeleteMapping("/api/products/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) {
        service.deleteProduct(id);
        return ApiResponse.ok(null);
    }

    // ============ 产品分类 ============
    @GetMapping("/api/product-categories")
    public ApiResponse<List<ProductCategory>> categories() {
        return ApiResponse.ok(service.categories());
    }

    @PostMapping("/api/product-categories")
    public ApiResponse<ProductCategory> createCategory(@Valid @RequestBody ProductCategoryRequest request) {
        return ApiResponse.ok(service.createCategory(request));
    }

    @PutMapping("/api/product-categories/{id}")
    public ApiResponse<ProductCategory> updateCategory(@PathVariable Long id, @Valid @RequestBody ProductCategoryRequest request) {
        return ApiResponse.ok(service.updateCategory(id, request));
    }

    @DeleteMapping("/api/product-categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        service.deleteCategory(id);
        return ApiResponse.ok(null);
    }

    // ============ 产品单位 ============
    @GetMapping("/api/product-units")
    public ApiResponse<List<ProductUnit>> units() {
        return ApiResponse.ok(service.units());
    }

    @PostMapping("/api/product-units")
    public ApiResponse<ProductUnit> createUnit(@Valid @RequestBody ProductUnitRequest request) {
        return ApiResponse.ok(service.createUnit(request));
    }

    @PutMapping("/api/product-units/{id}")
    public ApiResponse<ProductUnit> updateUnit(@PathVariable Long id, @Valid @RequestBody ProductUnitRequest request) {
        return ApiResponse.ok(service.updateUnit(id, request));
    }

    @DeleteMapping("/api/product-units/{id}")
    public ApiResponse<Void> deleteUnit(@PathVariable Long id) {
        service.deleteUnit(id);
        return ApiResponse.ok(null);
    }

    // ============ 合同 ============
    @GetMapping("/api/contracts")
    public ApiResponse<List<Contract>> contracts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.contracts(keyword, status));
    }

    @GetMapping("/api/contracts/{id}")
    public ApiResponse<Contract> contractDetail(@PathVariable Long id) {
        return ApiResponse.ok(service.contractDetail(id));
    }

    @PostMapping("/api/contracts")
    public ApiResponse<Contract> createContract(@Valid @RequestBody ContractRequest request) {
        return ApiResponse.ok(service.createContract(request));
    }

    @PutMapping("/api/contracts/{id}")
    public ApiResponse<Contract> updateContract(@PathVariable Long id, @Valid @RequestBody ContractRequest request) {
        return ApiResponse.ok(service.updateContract(id, request));
    }

    @DeleteMapping("/api/contracts/{id}")
    public ApiResponse<Void> deleteContract(@PathVariable Long id) {
        service.deleteContract(id);
        return ApiResponse.ok(null);
    }

    // ============ 回款 ============
    @GetMapping("/api/payments")
    public ApiResponse<List<Payment>> payments(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.payments(keyword, status));
    }

    @GetMapping("/api/payments/{id}")
    public ApiResponse<Payment> paymentDetail(@PathVariable Long id) {
        return ApiResponse.ok(service.paymentDetail(id));
    }

    @PostMapping("/api/payments")
    public ApiResponse<Payment> createPayment(@Valid @RequestBody PaymentRequest request) {
        return ApiResponse.ok(service.createPayment(request));
    }

    @PutMapping("/api/payments/{id}")
    public ApiResponse<Payment> updatePayment(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return ApiResponse.ok(service.updatePayment(id, request));
    }

    @DeleteMapping("/api/payments/{id}")
    public ApiResponse<Void> deletePayment(@PathVariable Long id) {
        service.deletePayment(id);
        return ApiResponse.ok(null);
    }
}
