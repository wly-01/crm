package com.crm.auth;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/data-scope")
public class DataScopeController {
 private final DataScope scope;
 @GetMapping public ApiResponse<?> description(){return ApiResponse.ok(scope.description());}
}
