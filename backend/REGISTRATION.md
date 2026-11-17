# 注册功能已停用

2026-11-12 按需求移除手机号注册、短信验证码、注册账号绑定接口及相关依赖和配置。
删除独立注册表 sys_user，保留 sys_employee 和员工登录。
历史002、003脚本仅作迁移历史保留，已有数据库勿重新执行。
清理脚本：database/migrations/013_remove_registration.sql。
未停止或卸载本机 Redis。
