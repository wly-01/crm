# CRM 后端

Java 17 + Spring Boot 3.5.16 + MyBatis 3.0.5 + MySQL 8。
采用 Controller → Service → Mapper，SQL 直接写在 Mapper 注解中，实体使用 Lombok 生成 getter/setter。

## 启动

在 `E:\CRM\backend` 执行：

```powershell
mvn spring-boot:run
```

沿用本机 `D:\apache-maven-3.10.0\conf\settings.xml`，依赖下载至 `D:\repository`。
默认连接 `127.0.0.1:3306/crm`，用户名、密码均为 root；可通过 DB_URL、DB_USERNAME、DB_PASSWORD 环境变量覆盖。
使用现有数据库，不自动建表或插入数据。服务端口 8080，与现有 Vite 代理匹配。

## 部门接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/departments?keyword=销售 | 部门树；keyword 可选，搜索名称并保留上级路径，按 sortOrder、id 排序 |
| GET | /api/departments/{id} | 部门详情 |
| POST | /api/departments | 新增部门 |
| PUT | /api/departments/{id} | 修改部门，提交完整字段 |
| DELETE | /api/departments/{id} | 删除部门 |

新增、修改请求示例：

```json
{"parentId":null,"name":"销售中心","manager":"张三"}
```

parentId 为 null 或 0 表示根部门，下级部门填写上级 ID；manager 可不填。
新增时自动生成唯一部门编码，排序默认为 0，状态默认为启用。修改只更新名称、上级和负责人，保留编码、排序和状态。
查询使用现有 v_department_page 视图，返回 id、parentId、name、manager、memberCount、createTime、code、sortOrder、status、children。
memberCount 为直属在职员工数（不含下级部门），createTime 格式为 YYYY-MM-DD。
禁止把上级设为自身或后代；有下级或员工（包括离职员工）的部门须先转移再删除。
部门编码全局唯一。HTTP 400 表示参数或业务规则错误，409 表示编码重复或关联冲突。

响应格式：`{"code":200,"message":"操作成功","data":...}`。

## 登录与鉴权

采用 JWT（jjwt 0.12.6）+ BCrypt 密码加密。登录返回 `{ token, user }`，`user` 含 `roles`（角色名数组）与 `permissions`（一级功能模块 key 数组），前端据此动态渲染菜单并做路由鉴权。除 `/api/auth/login` 外的所有 `/api/**` 请求须携带 `Authorization: Bearer <token>`。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/auth/login | 员工编号 + 密码登录 |
| GET | /api/auth/info | 获取当前登录用户信息 |
| POST | /api/auth/logout | 退出登录 |
| PUT | /api/auth/profile | 更新个人信息（姓名/手机/邮箱/微信/性别/生日/职务） |
| PUT | /api/auth/password | 修改密码（旧密码 + 新密码） |

## 员工 / 角色 / 权限接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/employees | 员工列表（含 roles 对象数组） |
| GET / POST / PUT / DELETE | /api/employees[/{id}] | 员工详情 / 新增 / 修改 / 删除 |
| GET | /api/roles | 角色列表（含 permissionIds） |
| GET / POST / PUT / DELETE | /api/roles[/{id}] | 角色详情 / 新增 / 修改 / 删除 |
| GET | /api/permissions/tree | 权限树 |

员工新增/修改请求示例：`{"name":"张三","phone":"13900001111","password":"123456","departmentId":1,"roleIds":[2,3],"email":"...","position":"...","gender":"男","accountStatus":1}`。一个员工只属一个部门（departmentId 单选）、可拥有多个角色（roleIds 多选）。

## 业务模块接口

各业务模块均为标准 CRUD，请求须携带 `Authorization: Bearer <token>`。

| 模块 | 路径 | 说明 |
|---|---|---|
| 线索 | /api/leads | 列表(可按 keyword/source/status 筛选) |
| 线索池 | /api/leads/pool | 线索池列表；`POST /api/leads/{id}/claim` 领取、`POST /api/leads/{id}/to-pool` 入池 |
| 客户 | /api/customers | 列表(可按 keyword/level 筛选) |
| 公海客户 | /api/customers/pool | 公海列表；`POST /api/customers/{id}/claim` 领取、`POST /api/customers/{id}/to-pool` 放公海 |
| 联系人 | /api/contacts | CRUD |
| 跟进记录 | /api/follows | 列表 + 新增 |
| 商机 | /api/opportunities | CRUD；`GET /api/opportunities/stats` 阶段统计 |
| 产品 | /api/products | CRUD |
| 合同 | /api/contracts | CRUD |
| 回款 | /api/payments | CRUD |
| 审批 | /api/approvals | 列表(按 tab=todo/done/mine)、新增、`POST /api/approvals/{id}/approve` 审批 |

## 首次启动与种子数据

`DataInitializer` 会在部门表为空时自动插入演示数据：9 个部门、5 个角色、6 个员工账号（密码均为 `123456`）。
`BusinessDataInitializer` 会在各业务表为空时自动插入演示数据：线索(含线索池)、客户(含公海)、联系人、跟进、商机、产品、合同、回款、审批。
业务表建表脚本见 `E:\CRM\database\business_tables.sql`。

| 账号 | 姓名 | 角色 | 可见功能 |
|---|---|---|---|
| admin | 林致远 | 系统管理员 | 全部 |
| 1001 | 张三 | 销售经理 | 工作台/待办/业务目标/线索/客户/商机/订单/数据 |
| 1003 | 赵强 | 销售专员 | 工作台/待办/业务目标/线索/客户/商机 |
| 1005 | 陈涛 | 财务专员 | 工作台/业务目标/订单/审批/数据 |

## 验证与打包

```powershell
mvn verify
java -jar target/crm-backend-0.0.1-SNAPSHOT.jar
```

> 注意：在 WorkBuddy 等会注入 `SERVER__PORT` 环境变量的终端中启动时，需显式指定端口：
> `mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8080"`

集成测试连接配置的 MySQL，测试数据在事务结束后回滚（自增 ID 可能产生间隔）。
覆盖页面表单的 HTTP 增改查删、搜索保留上级路径、树结构、循环检查、直属在职成员统计、员工删除限制，以及修改时保留编码/排序/状态。
