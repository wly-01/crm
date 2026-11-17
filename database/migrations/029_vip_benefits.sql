USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_promotion ADD COLUMN benefit_code VARCHAR(40) NULL COMMENT '自动VIP权益标识', ADD UNIQUE KEY uk_promotion_benefit(benefit_code);
INSERT INTO crm_promotion(name,type,audience,customer_ids,product_ids,categories,rate,threshold_amount,reduction,stackable,enabled,benefit_code) VALUES
('VIP日常采购九五折','DISCOUNT','VIP','[]','[]','[]',0.95,NULL,NULL,1,1,'VIP_DAILY'),
('VIP采购满三千减一百','FULL_REDUCTION','VIP','[]','[]','[]',NULL,3000,100,1,1,'VIP_FULL_3000'),
('VIP采购满五千减二百','FULL_REDUCTION','VIP','[]','[]','[]',NULL,5000,200,1,1,'VIP_FULL_5000');
