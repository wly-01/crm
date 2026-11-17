# 个人信息

PUT /api/auth/profile 更新当前登录员工的姓名、手机号、邮箱、微信、性别、出生日期、备注。
身份来自登录令牌，不接受请求中的员工 ID。
employeeNo、position、departmentId、roleIds 等字段不参与个人资料更新，即使伪造提交也不会写入。
手机号为必填中国大陆手机号，同步更新 username；邮箱校验格式。

右侧基本资料表单提供头像编辑。原图支持JPG/PNG/WebP，最大20MB，在浏览器中拖动、缩放裁剪后生成256×256 PNG。
选择和裁剪均不会请求保存接口，也不更新全局用户信息；退出页面或取消裁剪不会替换原头像。
点击表单保存后，以 avatar 字段同基本资料一起提交 PUT /api/auth/profile，事务更新 sys_employee.avatar。
未更换头像时省略 avatar 字段，后端保留原值。后端校验PNG格式、大小和256×256尺寸。
原 POST /api/auth/avatar 接口仅返回缩放后的预览，不再写数据库。
GET /api/auth/info 和登录结果包含 avatar、remark，前端刷新页面后仍能读取。
左侧信息卡片和顶部头像仅在保存成功后同步更新。无需新增数据库字段。

员工编码、职务、部门、角色通过员工管理修改；创建、修改、删除员工仅系统管理员角色可执行。
员工编辑现在支持修改编码，个人信息页始终将编码、职务和部门展示为只读。
资料查询按令牌员工ID定位，管理员修改编码后旧令牌仍可读取正确的个人信息。

旧数据库执行一次 database/migrations/004_employee_avatar.sql；全新数据库 schema.sql 已包含头像字段。
生成 JAR：mvn package -Pbusiness-package；在原服务终端 Ctrl+C 后启动 java -jar target/crm-backend-business.jar。
