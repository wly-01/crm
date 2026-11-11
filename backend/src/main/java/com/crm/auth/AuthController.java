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

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(service.login(request));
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
