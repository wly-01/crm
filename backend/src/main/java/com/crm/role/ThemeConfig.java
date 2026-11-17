package com.crm.role;

import lombok.Data;

// 主题样式配置
@Data
public class ThemeConfig {
    private Long id;
    private String primaryColor;
    private String sidebarBg;
    private String sidebarText;
    private String logoText;
    private String fontSize;
}
