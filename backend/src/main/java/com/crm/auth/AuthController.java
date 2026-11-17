package com.crm.auth;

import com.crm.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;
    private final LoginHistoryService history;

    @GetMapping("/login-history")
    public ApiResponse<?> loginHistory(@RequestParam(defaultValue="1") int page) {
        return ApiResponse.ok(history.mine(page));
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, jakarta.servlet.http.HttpServletRequest http) {
        Map<String,Object> result;
        try { result=service.login(request); }
        catch(com.crm.common.BusinessException e){ history.record(request.employeeNo(),http,"失败"); throw e; }
        history.record(request.employeeNo(),http,"成功");
        return ApiResponse.ok(result);
    }

    @GetMapping("/info")
    public ApiResponse<LoginUserInfo> info() {
        return ApiResponse.ok(service.info());
    }

    // 退出登录：前端本地清除 token 即可，这里保留空实现供前端调用
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok(null);
    }

    @PutMapping("/profile")
    public ApiResponse<LoginUserInfo> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(service.updateProfile(request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        service.changePassword(request);
        return ApiResponse.ok(null);
    }
}
