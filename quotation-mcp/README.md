# 报价 MCP · 历史查询与建议预览

独立 TypeScript MCP 服务，默认仅监听 `127.0.0.1:3103`。通过 CRM 后端访问当前用户、当前会话已关联客户的数据，不连接数据库。

## 工具范围

| 工具 | 能力 |
| --- | --- |
| list_customer_quotations | 分页查询该客户当前可见的正式报价列表 |
| get_customer_quotation | 查询指定报价与修订版本；商品快照和当前库存分开返回，商品明细支持分页 |
| list_quotation_proposals | 查询本会话已准备的建议预览摘要 |
| prepare_quotation_proposal | 通过现有报价规则核算金额，生成待人工确认的建议预览 |

**没有确认保存、审批、登记客户接受、转单工具。** 准备建议会写入AI预览表，但不会创建正式报价、占用库存或产生应收。`readOnlyHint` 对此工具设为 false，其他查询设为 true。

准备建议时必须先核实商品ID、数量、报价有效期和价格；未指定单价时按当前售价计算。特殊价格需要填写真实原因。正式保存只在CRM页面展示完整预览并由用户勾选确认后执行。

## 启动

```powershell
cd E:\CRM\quotation-mcp
npm ci
npm run build
# 仅首次配置时复制，已有.env不要覆盖
Copy-Item .env.example .env
npm start
```

配置 `QUOTATION_MCP_KEY`，至少32字符，与 `crm-agent/.env` 中同名配置一致。数据库需执行061、062、063迁移，并运行配套的新后端。

Streamable HTTP 地址 `http://127.0.0.1:3103/mcp`。请求头：

```text
Authorization: Bearer <QUOTATION_MCP_KEY>
X-CRM-Token: <当前CRM用户JWT，不带Bearer>
X-CRM-Session: <本人已关联客户的会话ID>
X-CRM-Run: <Java后端为当前助手轮次分配的runKey>
```

查询不要求 `X-CRM-Run`；准备建议要求其与后端当前进行中的会话轮次一致。模型不能通过工具参数覆盖会话、客户、用户或runKey。

## 保存与并发保护

- AI建议预览与正式报价分别存储，`pending` 明确表示尚未保存正式报价。
- 同一轮次相同请求复用同一份建议，避免工具重试重复堆积。
- 建议不可直接修改。调整商品、数量、价格或有效期时请在聊天中准备新建议。
- 页面“重新核价”重算保存的请求并增加预览版本，勾选确认状态重置。
- 正式保存前校验用户与客户权限、预览版本、商品状态、价格、规格及库存指纹；变化时拒绝保存，要求重新核价。
- 客户与商品记录在确认事务内锁定，正式报价和建议状态在同一事务中更新。
- 同一建议重复确认返回同一张正式报价，不重复建单；正式报价状态为草稿，仍须按原流程提交领导审批。
- 库存不足仅作为明确警示，允许按原报价规则保存草稿，不代表允许确认订单或承诺交期。
- 历史报价修订快照只读，当前库存单独标注查询时间；历史价格不代表现价。

## 后端接口

均位于 `/api/assistant/sessions/{sessionId}` 下，复用 CRM 登录认证：

```text
GET  /quotations
GET  /quotations/{quotationId}?revision=1
GET  /quote-proposals
POST /quote-proposals                         准备预览，要求有效runKey
POST /quote-proposals/{proposalId}/refresh     重新核价，要求expectedVersion
POST /quote-proposals/{proposalId}/confirm     页面人工确认，要求expectedVersion和confirmed:true
```

会话必须属于当前用户，且客户仍可访问。报价必须属于当前关联客户并在当前订单数据范围内；保存同时校验原报价创建权限。

## 验证

`npm test` 使用官方SDK客户端和模拟CRM验证工具发现、会话及轮次绑定、无正式保存工具、参数校验、预览摘要与CRM业务错误。后端 `AssistantQuotationIntegrationTest` 验证实际计价、幂等保存、价格和库存冲突、历史版本、客户范围与权限失效；测试不调用真实模型。
