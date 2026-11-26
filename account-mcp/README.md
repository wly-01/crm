# 回款与账款 MCP

独立只读 Streamable HTTP 服务，默认127.0.0.1:3106/mcp。

## 工具

- list_customer_accounts：当前会话客户的账款分页，all/outstanding/overdue，默认10条、最多30条。
- get_order_account：指定订单的原系统账款、回款和退款登记，两类流水分别分页并返回各自总数。

应收净额、已收、未收、退款、溢收及逾期状态复用AccountService计算，草稿和取消订单不算有效应收。现金退款与冲减欠款不得重复计算。系统登记不代表银行到账。接口不提供凭证号、历史未关联凭证或任何财务写入工具。

工具发现按员工订单查看权限过滤，每次调用再次校验会话归属、关联客户和订单数据范围。与原订单账款页一致，不额外授予财务权限。列表复用原账款服务的权限过滤后分页，不将当前页视为全客户汇总；数据量增长时可进一步下推SQL分页。

## 启动

npm ci，npm run build，npm test。复制.env.example为.env，配置至少32字符ACCOUNT_MCP_KEY，与crm-agent/.env同名密钥一致。npm start启动。请求需内部Bearer密钥、X-CRM-Token与X-CRM-Session，无固定账号回退。

启动脚本已增加3106服务。更新后端并手动重启，Agent通过ACCOUNT_MCP_URL连接。无需数据库迁移。

示例：查询这个客户的未收款订单；查询逾期账款；查询指定订单的回款和退款登记。详情查询成功后，AI页面查询来源可打开原订单的回款账款页签。
