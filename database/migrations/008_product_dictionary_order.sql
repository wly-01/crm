USE crm;
-- Preserve the current relative order while removing duplicate/gapped positions.
UPDATE crm_product_unit u JOIN
 (SELECT id,ROW_NUMBER() OVER(ORDER BY sort_order,id) AS position FROM crm_product_unit) ranks
 ON ranks.id=u.id SET u.sort_order=ranks.position;
UPDATE crm_product_category c JOIN
 (SELECT id,ROW_NUMBER() OVER(ORDER BY sort_order,id) AS position FROM crm_product_category) ranks
 ON ranks.id=c.id SET c.sort_order=ranks.position;
-- Existing '个' and '支' used the same code differing only by case.
UPDATE crm_product_unit SET code='ITEM' WHERE name='个' AND LOWER(code)='piece';
