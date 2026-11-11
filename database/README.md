# 设置模块数据库

全新数据库依次执行 `schema.sql`、`page_views.sql`、`seed_permissions.sql`。
已使用旧版 schema.sql 的数据库，只执行一次 `migrations/001_align_settings_pages.sql`，再执行视图和权限脚本。
`CREATE TABLE IF NOT EXISTS` 不会修改已有表，升级必须使用迁移脚本。

## 页面字段对应

| 页面 | 数据库 |
|---|---|
| 部门负责人 manager | sys_department.manager，可选姓名文本，与当前输入框一致 |
| 部门上级 parentId | parent_id，根部门为 NULL，页面的 0 由后端转为 NULL |
| 员工 phone | mobile；作为登录手机号时同时写入 username，沿用其唯一约束 |
| 员工 department | department_id 关联部门，通过查询返回部门名称 |
| 员工 roles | sys_employee_role 关联角色，返回角色名称数组，写入时使用角色 ID |
| 员工 position/wechat/birth/gender/remark | 对应同名列 |
| 员工在职/离职 | employment_status：1在职、0离职 |
| 员工账号状态 | status：1正常、0禁用；保留原有2离职兼容旧逻辑 |
| 角色 desc | description |
| 角色 permissions | sys_role_permission 关联权限，页面字符串对应 sys_permission.code |
| createTime | created_at 格式化，不额外存储日期字段 |
| memberCount | 实时统计直属部门或角色的在职员工，禁用账号仍计入；不包含下级部门 |

提供 v_department_page、v_employee_page、v_role_page 三个只读用途视图，供后端查询。
员工视图不暴露密码；roles 数组、部门 children 树和权限树由后端组装，不存逗号字符串。
角色权限矩阵由角色、权限及关联表查询生成，不新建矩阵表。

部门表 code 和员工 employee_no、username 仍为必填。页面未填写编码时由后端生成；
手机号作为账号时由后端同步写入 username，修改手机号也需同步账号。
密码由后端哈希后写入 password_hash，编辑时密码留空表示不修改，不保存明文或默认密码。
性别未填写应转为 NULL，出生日期空值同理。

权限初始化脚本依据当前 org-data.js 权限树，并补充路由中的 todo、target 和权限管理入口。
脚本可重复执行，不更改已有权限内容、不分配角色授权，不导入演示角色或脱敏员工。
半选父节点用于展示，不应仅凭父节点关联推断拥有全部子权限；全选父模块时需保存具体子权限。

本次仅调整设置模块和相关个人信息字段。当前前端仍使用 org-data.js 演示数据，数据库修改本身不会使页面自动持久化。
部门后端已适配 manager、自动生成编码及视图字段；最新页面仍须将演示数据操作替换为接口调用。
