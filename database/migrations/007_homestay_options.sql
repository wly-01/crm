USE crm;
UPDATE crm_product SET category='一次性拖鞋' WHERE code='MS-TX-001';
UPDATE crm_product SET category='一次性牙刷' WHERE code='MS-YS-001';
INSERT INTO crm_product_unit(name,code,sort_order,status,remark)
SELECT '只','SINGLE',9,'启用','枕芯等单件用品'
WHERE NOT EXISTS(SELECT 1 FROM crm_product_unit WHERE name='只' OR code='SINGLE');
