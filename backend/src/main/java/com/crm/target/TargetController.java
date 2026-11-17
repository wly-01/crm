package com.crm.target;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequiredArgsConstructor @RequestMapping("/api/targets")
public class TargetController {
 private final TargetService service;
 @GetMapping public ApiResponse<?> list(){return ApiResponse.ok(Map.of("today",java.time.LocalDate.now().toString(),"canManage",service.canManage(),"targets",service.list(),"staff",service.staff()));}
 @PostMapping public ApiResponse<?> create(@RequestBody TargetService.Request r){return ApiResponse.ok(service.save(null,r));}
 @PutMapping("/{id}") public ApiResponse<?> update(@PathVariable Long id,@RequestBody TargetService.Request r){return ApiResponse.ok(service.save(id,r));}
 @DeleteMapping("/{id}") public ApiResponse<?> delete(@PathVariable Long id){service.delete(id);return ApiResponse.ok(null);}
}
