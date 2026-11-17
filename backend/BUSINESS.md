# 业务接口与角色

沿用当前前端和业务表，订单模块对应现有合同、回款页面，不另建重复订单模型。

| 角色 | 操作 |
|---|---|
| 系统管理员 | 全部业务接口 |
| 商品管理员 | 产品查询、新增、修改、删除 |
| 销售人员 | 查询产品，只能查看分配给自己的线索，可将自己的线索转客户 |
| 运营人员 | 新增、编辑、分配线索，管理线索池 |

客户、联系人、跟进、商机、合同及回款使用 sys_role_permission 中的模块权限。
多角色权限合并；线索管理员范围为系统管理员和运营人员，其他账号仅能访问自己负责的线索。
销售角色不能通过领取池中线索绕过运营分配。列表和详情均检查归属。
产品写入严格限制系统管理员和商品管理员，不以菜单是否显示作为鉴权依据。

沿用 /api/products、/api/leads、/api/customers、/api/contacts、/api/follows、
/api/opportunities、/api/contracts、/api/payments 的原有 CRUD 接口。

新增：
- GET /api/leads/assignees：正常在职销售员工选项，仅运营/系统管理员。
- POST /api/leads/{id}/assign：{"employeeId":员工ID}，分配并从线索池移出。
- POST /api/leads/{id}/convert：归属校验后事务创建客户并更新线索状态，禁止重复转化。

前端线索负责人改为员工选择，提交 ownerId；后端从员工表读取姓名，忽略客户端传入姓名。
编辑未提交 ownerId 时保留原负责人，重新分配请选择员工；解除归属使用转入线索池。
客户、商机和合同传入 customerId 时，校验客户存在并读取真实客户名称。
产品价格、商机金额、合同金额不能为负数，商机概率为0到100。
回款必须关联现有合同，已收金额不能为负或超过应收；合同已有回款时禁止删除。

测试：mvn test -Dtest=BusinessAccessTest,LeadAccessTest,BusinessModulesIntegrationTest
MySQL 集成测试使用事务回滚，不保留测试业务记录。
本次不自动调整现有角色授权，也不后台启动服务；打包后由终端手动启动。

如旧 JAR 正在使用，可用 mvn package -Pbusiness-package 生成 target/crm-backend-business.jar。
在旧服务终端 Ctrl+C 停止后，运行 java -jar target/crm-backend-business.jar。

产品分类、单位排序为从1开始的位置：新增不传sortOrder时追加，传入已有位置时自动顺移；编辑移动、删除后保持连续。
分类和单位编码比较时忽略大小写，重复编码拒绝保存；名称改动会在同一事务中同步产品档案。
产品档案已使用的分类、单位不能删除。产品表的分类/单位字段长度已与字典一致。
现有库排序修复见008_product_dictionary_order.sql，长度调整见009_product_dictionary_lengths.sql。
