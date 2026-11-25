USE crm;
SET NAMES utf8mb4;
-- Generated business scenarios, not evidence of actual customer requests or transactions.
START TRANSACTION;
INSERT IGNORE INTO sys_role_display_order(role_id,sort_order)
SELECT id,100+id FROM sys_role WHERE id NOT IN(SELECT role_id FROM sys_role_display_order);
INSERT INTO crm_quotation(quotation_no,customer_id,customer_name,owner_id,name,quotation_date,valid_until,request_json,price_snapshot,amount,special_reason,remark)
SELECT CONCAT('BJ-20261124-00',c.id),c.id,c.name,c.owner_id,CONCAT(c.name,'冬季客房毛毯采购报价'),CURRENT_DATE,DATE_ADD(CURRENT_DATE,INTERVAL 14 DAY),
JSON_OBJECT('customerId',c.id,'name',CONCAT(c.name,'冬季客房毛毯采购报价'),'quotationDate',DATE_FORMAT(CURRENT_DATE,'%Y-%m-%d'),'validUntil',DATE_FORMAT(DATE_ADD(CURRENT_DATE,INTERVAL 14 DAY),'%Y-%m-%d'),'items',JSON_ARRAY(JSON_OBJECT('productId',p.id,'quantity',20,'unitPrice',p.price)),'reason',NULL,'remark','具体数量、交货安排及采购意向待进一步沟通确认','expectedRevision',0),
JSON_OBJECT('quote',JSON_OBJECT('items',JSON_ARRAY(JSON_OBJECT('productId',p.id,'productName',p.name,'unit',p.unit,'quantity',20,'originalPrice',p.price,'dealPrice',p.price,'originalAmount',p.price*20,'payableAmount',p.price*20,'discountAmount',0,'bundleName',NULL)),'originalAmount',p.price*20,'payableAmount',p.price*20,'discountAmount',0,'discounts',JSON_ARRAY(JSON_OBJECT('name','报价单协议价','amount',0))),
'products',JSON_ARRAY(JSON_OBJECT('id',p.id,'name',p.name,'price',p.price,'unit',p.unit,'spec',p.spec,'status',p.status,'available_stock',p.stock-p.reserved_stock))),
p.price*20,NULL,'具体数量、交货安排及采购意向待进一步沟通确认'
FROM crm_customer c JOIN crm_product p ON p.id=70+c.id
WHERE c.id IN(1,2,3) AND c.in_pool=0 AND p.status='在售'
AND NOT EXISTS(SELECT 1 FROM crm_quotation q WHERE q.quotation_no=CONCAT('BJ-20261124-00',c.id));
INSERT INTO crm_quotation_event(quotation_id,revision,action,note,operator_id,snapshot)
SELECT q.id,q.revision,'创建草稿','整理客房毛毯采购报价草稿，尚未提交审批或登记客户接受',e.id,q.price_snapshot
FROM crm_quotation q JOIN sys_employee e ON e.employee_no='admin'
WHERE q.quotation_no IN('BJ-20261124-001','BJ-20261124-002','BJ-20261124-003')
AND NOT EXISTS(SELECT 1 FROM crm_quotation_event v WHERE v.quotation_id=q.id);
INSERT INTO crm_after_sales_ticket(ticket_no,request_key,order_id,type,description,applicant_id,assignee_id)
SELECT CONCAT('AS-20261124-',e.employee_no),CONCAT('AS20261124-',e.employee_no,'-consultation'),o.id,'咨询',
CASE e.employee_no WHEN 'E1086' THEN '待核对订单商品的日常清洁与保养方式，整理使用说明' WHEN 'E1087' THEN '待核对订单包装规格和仓储保存条件，整理答复内容' ELSE '待核对后续补货周期及服务联系方式，安排首次沟通' END,a.id,e.id
FROM sys_employee e JOIN sys_employee a ON a.employee_no='admin' JOIN crm_sales_order o ON o.id=51 AND o.status='已确认'
WHERE e.employee_no IN('E1086','E1087','E1088') AND e.status=1 AND e.employment_status=1
AND NOT EXISTS(SELECT 1 FROM crm_after_sales_ticket t WHERE t.request_key=CONCAT('AS20261124-',e.employee_no,'-consultation'));
INSERT INTO crm_after_sales_event(ticket_id,action,note,operator_id)
SELECT t.id,'创建工单',t.description,t.applicant_id FROM crm_after_sales_ticket t
WHERE t.request_key LIKE 'AS20261124-%-consultation'
AND NOT EXISTS(SELECT 1 FROM crm_after_sales_event v WHERE v.ticket_id=t.id);
INSERT INTO crm_repurchase_plan(customer_id,product_id,cycle_days,first_due_date,enabled,remark,created_by)
SELECT c.id,p.id,90,DATE_ADD(CURRENT_DATE,INTERVAL 30 DAY),1,'冬季客房用品采购联系计划；首次到期时确认实际需求，未登记既往采购',e.id
FROM crm_customer c JOIN crm_product p ON p.id=70+c.id JOIN sys_employee e ON e.employee_no='admin'
WHERE c.id IN(1,2,3) AND c.in_pool=0 AND p.status='在售'
AND NOT EXISTS(SELECT 1 FROM crm_repurchase_plan r WHERE r.customer_id=c.id AND r.product_id=p.id);
COMMIT;
