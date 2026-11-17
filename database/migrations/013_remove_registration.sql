USE crm;
-- 按需求停用注册；仅删除独立注册表，保留员工登录数据。
DROP TABLE IF EXISTS sys_user;
