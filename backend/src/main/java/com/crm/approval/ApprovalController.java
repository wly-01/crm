package com.crm.approval;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/approvals") @RequiredArgsConstructor
public class ApprovalController {
 private final ApprovalService service;private final ApprovalSettingsService settings;
 @GetMapping public ApiResponse<?> list(@RequestParam(required=false) String tab){return ApiResponse.ok(service.list(tab));}
 @GetMapping("/{id}") public ApiResponse<?> detail(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @PostMapping("/price") public ApiResponse<?> price(@RequestBody ApprovalService.PriceRequest r){return ApiResponse.ok(service.price(r));}
 @PostMapping("/{id}/approve") public ApiResponse<?> review(@PathVariable Long id,@RequestBody ApprovalService.Decision r){return ApiResponse.ok(service.reviewClient(id,r));}
 public record Note(String reason){}
 @PostMapping("/{id}/withdraw") public ApiResponse<?> withdraw(@PathVariable Long id,@RequestBody Note r){service.withdraw(id,r.reason());return ApiResponse.ok(null);}
 @PostMapping("/{id}/resubmit") public ApiResponse<?> resubmit(@PathVariable Long id,@RequestBody Note r){return ApiResponse.ok(service.resubmit(id,r.reason()));}
 public record Assignment(Long employeeId,String reason){}
 @PostMapping("/{id}/assign") public ApiResponse<?> assign(@PathVariable Long id,@RequestBody Assignment r){service.assign(id,r.employeeId(),r.reason());return ApiResponse.ok(null);}
 @GetMapping("/settings") public ApiResponse<?> settings(){return ApiResponse.ok(settings.settings());}
 @PutMapping("/rules/{type}") public ApiResponse<?> rule(@PathVariable String type,@RequestBody ApprovalSettingsService.RuleRequest r){settings.rule(type,r);return ApiResponse.ok(null);}
 @PostMapping("/delegations") public ApiResponse<?> delegate(@RequestBody ApprovalSettingsService.DelegationRequest r){settings.delegation(r);return ApiResponse.ok(null);}
 @PostMapping("/delegations/{id}/revoke") public ApiResponse<?> revoke(@PathVariable Long id,@RequestBody Note r){settings.revoke(id,r.reason());return ApiResponse.ok(null);}
 @PostMapping("/{id}/remind") public ApiResponse<?> remind(@PathVariable Long id,@RequestBody Note r){service.remind(id,r.reason());return ApiResponse.ok(null);}
 @PostMapping("/{id}/steps/{seq}/assign") public ApiResponse<?> assignStep(@PathVariable Long id,@PathVariable int seq,@RequestBody Assignment r){service.assignStep(id,seq,r.employeeId(),r.reason());return ApiResponse.ok(null);}
 @GetMapping("/statistics") public ApiResponse<?> statistics(@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate start,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate end){return ApiResponse.ok(service.statistics(start,end));}
}
