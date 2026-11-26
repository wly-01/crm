# 客户与跟进 MCP

独立运行的只读 MCP Server，默认本机3102端口。使用官方 TypeScript MCP SDK v1，提供当前AI会话所关联客户的查询工具，不直接连接数据库。

## 工具

| 工具 | 用途 |
| --- | --- |
| get_linked_customer | 当前关联客户的名称、联系人、等级、行业、负责人和最近跟进时间 |
| list_customer_follows | 分页读取真实跟进记录，包括线索转客户后继承的记录 |
| list_customer_prices | 按订单权限过滤的历史成交价、来源订单、日期和版本状态 |

所有工具不接受 customerId。由可信调用链传入的会话ID决定关联客户，后端再次检查会话创建者、客户归属和模块权限。无法通过在工具参数里填写另一个客户ID切换客户。

默认不向模型返回电话号码、邮箱、客户备注或联系人列表；本地CRM侧栏按权限显示必要客户资料。跟进内容本身可能包含客户提供的信息，调用模型前需按实际业务规范使用。

## 启动

```powershell
cd E:\CRM\customer-mcp
npm ci
npm run build
# 首次配置时复制；已有本地配置不要覆盖
Copy-Item .env.example .env
npm start
```

配置 `CUSTOMER_MCP_KEY`，至少32字符，与 `crm-agent/.env` 中同名密钥一致。`CRM_API_BASE_URL` 默认 `http://127.0.0.1:8080/api`。用户JWT不写入此项目配置，每次请求单独传入。

地址 `http://127.0.0.1:3102/mcp`，Streamable HTTP、JSON响应模式，请求头：

```text
Authorization: Bearer <CUSTOMER_MCP_KEY>
X-CRM-Token: <本次请求用户的CRM JWT，不带Bearer>
X-CRM-Session: <该用户的已绑定客户会话ID>
```

这是一条面向CRM内部Agent的连接方式，不是匿名客户查询服务。WorkBuddy如需直接使用，也必须提供本人有效JWT及已绑定客户的本人会话ID，不应共享其他用户身份。

接口依赖数据库迁移061、062及匹配的新后端。未关联、归属转交、权限不足、进入公海、客户删除或访问其他用户会话时，后端拒绝读取。服务本身不能更改客户、跟进或报价。

## 分页和口径

- 客户选择：Java后端按数据范围筛选后进行SQL计数及分页，默认20条。
- 跟进记录：SQL分页，按跟进时间、ID降序，默认10条，最多50条。
- 成交价：复用现有成交价历史及订单范围过滤后分页，尚未改成SQL分页，返回 `pagination: filtered-history`。
- 历史价格包括版本及来源订单状态，应区分当前价格快照、旧版本及取消订单；不代表当前报价已被批准。

## 验证

```powershell
npm test
```

测试使用SDK客户端和临时模拟后端，验证工具发现、固定会话路径、用户凭证隔离、非法参数和身份拒绝、个人联系字段裁剪以及跟进和成交价分页参数。
