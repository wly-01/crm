package com.crm.role;

import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/theme")
@RequiredArgsConstructor
public class ThemeConfigController {
    private final RoleService roleService;

    // 获取主题配置
    @GetMapping
    public ApiResponse<ThemeConfig> get() {
        return ApiResponse.ok(roleService.getThemeConfig());
    }

    // 更新主题配置
    @PutMapping
    public ApiResponse<ThemeConfig> update(@RequestBody ThemeConfig request) {
        return ApiResponse.ok(roleService.updateThemeConfig(request));
    }
}
