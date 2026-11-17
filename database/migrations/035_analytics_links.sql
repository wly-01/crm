USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_lead
 ADD contacted_at DATETIME NULL COMMENT '系统记录首次从其他状态改为已联系的时间；历史不回填',
 ADD converted_at DATETIME NULL COMMENT '系统转客户的实际时间；历史不回填',
 ADD converted_customer_id BIGINT UNSIGNED NULL COMMENT '转化操作创建的客户ID',
 ADD CONSTRAINT fk_lead_converted_customer FOREIGN KEY(converted_customer_id) REFERENCES crm_customer(id);
UPDATE sys_permission SET name='销售与回款分析' WHERE code='data:payment' AND name IN('合同回款分析','订单回款分析');
