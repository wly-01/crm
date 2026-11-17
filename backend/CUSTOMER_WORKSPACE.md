# 客户经营详情与复购提醒

升级脚本 database/migrations/031_customer_workspace.sql 已在本机执行。新增 crm_repurchase_plan；crm_follow 增加 owner_id、next_contact_at，不改写已有订单或历史沟通内容。

客户列表显示累计已确认采购金额、订单数及最近确认日期。点击客户名称或“详情”，进入档案、采购订单、已采购产品、联系人、跟进记录及复购计划。

采购汇总仅包含状态为“已确认”的销售订单，草稿和取消订单不计入。产品汇总按产品ID计算数量及订单明细实付小计。

复购计划绑定客户和产品，周期1至730天；同一客户产品只保留一项计划。提醒日期取首次提醒日期、最近已确认采购日期加周期、延期日期中的最晚日期。未发生已确认采购时使用首次提醒日期。取消采购订单后，下次查询会按剩余有效采购重算。可停用、编辑、删除计划；编辑计划会清除旧延期。

新增跟进由服务端记录实际操作员工及时间，可设置未来的下次联系时间。“提醒调整”独立记录延期操作与原因，不充当真实沟通，也不清除原定下次联系时间。

客户列表的“跟进与复购提醒”可查已到期、近7天及全部计划和下次联系安排。管理员、运营、销售经理查看所有提醒，其他人员只查看自己负责客户的提醒。客户详情读取沿用现有客户模块权限；写入跟进或计划仅允许管理员、运营、销售经理及负责该客户的销售人员，公海客户需先领取。

当前使用站内实时查询提醒，不自动发送短信，也不自动生成采购或沟通事实。已有客户不会自动添加未经确认的采购周期，需在客户详情中设置。

接口：GET /api/customers/{id}/workspace；GET /api/customers/repurchase-reminders；POST /api/customers/{id}/activities；POST /api/customers/{id}/repurchase-plans；PUT/DELETE /api/customers/{id}/repurchase-plans/{planId}；POST /api/customers/{id}/repurchase-plans/{planId}/snooze。
