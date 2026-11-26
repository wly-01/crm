# 售后与退货 MCP

独立只读服务，127.0.0.1:3105/mcp。工具：list_customer_tickets、get_customer_ticket、list_order_returns。按会话关联客户隔离，发现工具时按员工权限过滤，每次调用再次验证。售后工单保留原负责人/申请人范围；退货必须具备订单权限和订单数据范围。

查询工单、处理记录、退货申请数量、实收与良品数量、差异结案状态及原因、退款是否登记。不提供验收、审批、结案或退款写入，不暴露财务流水。未验收数量为空，不等于0；退款登记不代表银行到账。每页默认10条、最多30条，需根据total继续翻页。

安装npm ci，构建npm run build，测试npm test。复制.env.example为.env并配置至少32字符AFTER_SALES_MCP_KEY，与Agent同名配置一致。npm start启动；请求需服务Bearer密钥、X-CRM-Token、X-CRM-Session。没有固定员工凭证回退。更新Java后端和Agent；无数据库迁移。

示例：查询当前客户售后工单；先查客户订单，再查询指定订单的退货验收与差异结案记录。售后角色仍需有客户资料权限才能使用客户绑定会话，不自动提升权限。
