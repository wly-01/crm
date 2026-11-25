package com.crm.approval;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor
public class ContractApprovalController {
 private final ContractApprovalService service;
 @GetMapping("/api/contracts/{id}/approvals") public ApiResponse<?> history(@PathVariable Long id){return ApiResponse.ok(service.list("all",id));}
 @GetMapping("/api/contract-approvals") public ApiResponse<?> list(@RequestParam(defaultValue="todo") String tab,@RequestParam(required=false) Long contractId){return ApiResponse.ok(service.list(tab,contractId));}
 @GetMapping("/api/contract-approvals/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping("/api/contracts/{id}/approval") public ApiResponse<?> submit(@PathVariable Long id,@RequestBody ContractApprovalService.Submission r){return ApiResponse.ok(service.submit(id,r.reason()));}
 @PostMapping("/api/contract-approvals/{id}/review") public ApiResponse<?> review(@PathVariable Long id,@RequestBody ContractApprovalService.Decision r){return ApiResponse.ok(service.review(id,r));}
 @PostMapping("/api/contract-approvals/{id}/withdraw") public ApiResponse<?> withdraw(@PathVariable Long id){service.withdraw(id);return ApiResponse.ok(null);}
}
