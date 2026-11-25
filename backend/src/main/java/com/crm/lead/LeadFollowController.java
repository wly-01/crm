package com.crm.lead;
import com.crm.common.ApiResponse;
import com.crm.customer.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/leads/{id}/follows")
public class LeadFollowController {
 private final FollowService service;
 @GetMapping public ApiResponse<?> list(@PathVariable Long id){return ApiResponse.ok(service.forLead(id));}
 @PostMapping public ApiResponse<?> create(@PathVariable Long id,@RequestBody FollowRequest r){return ApiResponse.ok(service.create(new FollowRequest(null,r.method(),r.content(),id,r.contactPerson(),r.followTime(),r.result(),r.nextContactAt())));}
}
