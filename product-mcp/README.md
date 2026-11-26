# 慕安 CRM 产品 MCP Server

独立 TypeScript 服务，使用官方 `@modelcontextprotocol/sdk` v1 与 Streamable HTTP，通过现有 CRM HTTP 接口访问数据，不直接访问 MySQL，不修改原有前后端代码。

## 运行

要求 Node.js 22.9+（推荐当前 Node.js 22/24 LTS）、npm，以及可用的 CRM 后端。服务可单独启动；健康检查成功并不表示已连接 CRM。

```powershell
cd E:\CRM\product-mcp
npm ci
npm run build
Copy-Item .env.example .env
```

已有 `.env` 时跳过复制，避免覆盖本地配置。编辑 `.env`：

- `CRM_API_BASE_URL`：后端 API 根路径，默认 `http://127.0.0.1:8080/api`。
- `CRM_API_TOKEN`：当前有效的 CRM JWT，不带 Bearer 前缀。可从已登录 CRM 浏览器开发者工具的本地存储 `crm_token` 中取得；仅保存在本机，不发到聊天或提交仓库。过期或修改密码后更新并重启 MCP。
- `MCP_API_KEY`：独立随机访问密钥，至少 32 字符。它与 CRM JWT 不同。
- `MCP_PORT`：默认 3100，仅监听 `127.0.0.1`。
- `MCP_ENABLE_WRITES`：默认 false；true 时注册写入工具。

```powershell
npm start
```

地址：`http://127.0.0.1:3100/mcp`。健康检查：`http://127.0.0.1:3100/health`。前台启动可按 Ctrl+C 停止；不占用 CRM 8080 端口。

本次创建时已经生成忽略的本机 `.env`，包含随机 MCP 密钥，CRM JWT 留空；不要重新用模板覆盖它。

## 工具

| 工具 | 参数与用途 |
| --- | --- |
| list_products | keyword、category、status、page、pageSize；默认20条、最多100条 |
| get_product | id；产品详情 |
| list_product_categories | 分类与属性定义 |
| list_product_units | 计量单位 |
| get_product_inventory | id；实物、占用、安全和可用库存，未知库存为null |
| create_product | product、confirmed:true；新增，初始库存固定0 |
| update_product | id、完整product、confirmed:true；全量资料更新，不修改库存 |
| set_product_status | id、status（在售/下架）、confirmed:true |

默认仅前五个查询工具可见。写入开关不代替 CRM 权限，所有调用使用配置账号的身份。没有删除工具，也不提供直接库存调整、审批或自动退款。

`product` 必须有 name、price；支持 category、code、unit、status、spec、brand、material、color、source、sortOrder、remark、attributes、packings。不接受 stock。分类和包装格式按 CRM 现有规则校验。

更新前先查询详情并提供全部需要保留的字段：后端是 PUT 资料更新，不是 PATCH。部分扩展字段的 null 由后端保留旧值，不能据此清空。上下架工具也基于读取后 PUT，未增加原产品模块没有的乐观锁；多人同时改资料仍可能冲突，请避免并行写同一产品。

confirmed 是调用参数的显式确认标志，不能证明用户已经确认，客户端仍需在执行写入前取得用户同意。所有共享本机密钥的客户端使用同一 CRM 身份，这不是多用户 OAuth 服务；不要直接暴露到公网。

## 客户端连接

使用支持 Streamable HTTP 与自定义请求头的 MCP 客户端：

```json
{
  "mcpServers": {
    "muan-products": {
      "url": "http://127.0.0.1:3100/mcp",
      "headers": {"Authorization": "Bearer <本机.env中的MCP_API_KEY>"}
    }
  }
}
```

这是通用配置示意，不同客户端配置键可能不同；本服务不提供 stdio 或旧版 SSE 地址。不要把 CRM JWT 填入上述客户端请求头。

SDK 连接示例：

```javascript
import { Client } from '@modelcontextprotocol/sdk/client/index.js';
import { StreamableHTTPClientTransport } from '@modelcontextprotocol/sdk/client/streamableHttp.js';
const client = new Client({name:'crm-product-client',version:'1.0.0'});
await client.connect(new StreamableHTTPClientTransport(new URL('http://127.0.0.1:3100/mcp'), {
  requestInit: {headers: {Authorization: `Bearer ${process.env.MCP_API_KEY}`}}
}));
console.log(await client.listTools());
console.log(await client.callTool({name:'list_products',arguments:{keyword:'毛巾',page:1,pageSize:20}}));
await client.close();
```

## 测试与边界

```powershell
npm test
```

测试使用本机模拟 CRM 和官方 SDK 客户端，覆盖 HTTP 初始化、工具发现、五个查询、三个写入、确认参数、非法ID、库存写入限制、访问鉴权及 Origin 检查、CRM 业务和HTTP错误。不会创建真实 CRM 产品；上线使用前需用有效账号完成真实接口验收。

现有 `/api/products` 返回全量数据，因此分页在 MCP 内存中执行；未宣称为数据库分页。服务不缓存 JWT、不自动续期、不记录凭证日志；日志写至标准错误。超时15秒、禁止跟随后端重定向。`/health` 不检测数据库或CRM可达性。

## 项目结构

```text
src/client.ts       CRM 请求封装
src/server.ts       MCP 工具与参数定义
src/index.ts        HTTP 入口、鉴权与启动
 test/              SDK 协议及后端请求测试
.env.example        可公开配置模板
package-lock.json   锁定依赖
```

参考：[官方 SDK 服务端文档](https://ts.sdk.modelcontextprotocol.io/server)。当前使用 v1 包的稳定接口，锁文件记录实际安装版本，升级到其他主版本前需重新验证协议与依赖。
