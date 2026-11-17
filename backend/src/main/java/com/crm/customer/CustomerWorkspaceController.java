package com.crm.customer;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
@RestController @RequiredArgsConstructor @RequestMapping("/api/customers")
public class CustomerWorkspaceController {
 private final CustomerWorkspaceService service;
 @GetMapping("/{id}/workspace") public ApiResponse<?> workspace(@PathVariable Long id){return ApiResponse.ok(service.detail(id));}
 @GetMapping("/repurchase-reminders") public ApiResponse<?> reminders(){return ApiResponse.ok(service.reminders());}
 @PostMapping("/{id}/activities") public ApiResponse<?> follow(@PathVariable Long id,@RequestBody CustomerWorkspaceService.FollowRequest r){service.follow(id,r);return ApiResponse.ok(null);}
 @PostMapping("/{id}/repurchase-plans") public ApiResponse<?> plan(@PathVariable Long id,@RequestBody CustomerWorkspaceService.PlanRequest r){return ApiResponse.ok(service.savePlan(id,null,r));}
 @PutMapping("/{id}/repurchase-plans/{planId}") public ApiResponse<?> plan(@PathVariable Long id,@PathVariable Long planId,@RequestBody CustomerWorkspaceService.PlanRequest r){return ApiResponse.ok(service.savePlan(id,planId,r));}
 @DeleteMapping("/{id}/repurchase-plans/{planId}") public ApiResponse<?> delete(@PathVariable Long id,@PathVariable Long planId){service.deletePlan(id,planId);return ApiResponse.ok(null);}
 public record Snooze(LocalDate date,String reason){}
 @PostMapping("/{id}/repurchase-plans/{planId}/snooze") public ApiResponse<?> snooze(@PathVariable Long id,@PathVariable Long planId,@RequestBody Snooze r){service.snooze(id,planId,r.date(),r.reason());return ApiResponse.ok(null);}
}
