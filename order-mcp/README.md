# 订单与履约 MCP

独立 Streamable HTTP 服务，默认监听127.0.0.1:3104/mcp，复用CRM登录用户的权限和会话关联客户。不直接访问数据库，无订单、发货、签收写入工具。

## 工具

- `list_customer_orders`：订单分页，默认10条，最多30条。按客户及员工订单范围过滤。
- `get_customer_order_fulfillment`：订单商品、库存占用、发货批次和签收状态。先验证客户归属，再复用原订单权限。草稿、取消订单不可解释为待发货承诺。

工具发现阶段检查订单查看权限，无权限不提供工具；每次执行仍重新检查权限和会话归属。当前方案并未将现有所有MCP工具统一进行权限预过滤。

## 启动

执行 `npm ci`、`npm run build`。复制.env.example为.env，配置至少32字符ORDER_MCP_KEY，与crm-agent/.env中的同名配置一致。执行 `npm start`。

请求必须包含内部服务Bearer密钥、X-CRM-Token用户JWT、X-CRM-Session会话ID；没有固定账号回退。Agent通过ORDER_MCP_URL和ORDER_MCP_KEY连接，仅在关联客户的会话中提供订单工具。

本次不需要数据库迁移。更新后端JAR并手动重启，再更新Agent进程。启动脚本已包含3104服务。

示例：查询当前客户订单；查询订单的未发数量与物流签收情况。查询是系统记录，不保证实际运输位置或交期。

订单列表支持filter=all/unshipped/unsigned：后两者仅统计已确认订单。remaining_quantity来自原订单占用明细数量减已发数量，unsigned_batches来自未签收物流批次数；分页total是筛选后总数。请继续翻页读取，不将一页当作全部。

## 仓储与售后专用查询

无需绑定客户：list_fulfillment_orders、list_return_inspections、get_fulfillment_order复用原仓储接口；list_my_tickets、get_my_ticket复用原售后工单范围。工具按权限发现，保留客户资料隔离，不提供客户、账款或报价权限。新建未关联会话即可使用，已绑定但失去客户权限的旧会话仍不可查询，请新建业务会话。
