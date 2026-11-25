USE crm;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS crm_order_contract (
  order_id BIGINT NOT NULL PRIMARY KEY,
  contract_id BIGINT UNSIGNED NOT NULL,
  operator_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_order_contract_contract (contract_id),
  CONSTRAINT fk_order_contract_order FOREIGN KEY (order_id) REFERENCES crm_sales_order(id),
  CONSTRAINT fk_order_contract_contract FOREIGN KEY (contract_id) REFERENCES crm_contract(id)
) ENGINE=InnoDB COMMENT='订单最多关联一份合同，同一合同可对应多笔订单';

CREATE TABLE IF NOT EXISTS crm_order_contract_event (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  before_contract_id BIGINT UNSIGNED NULL,
  after_contract_id BIGINT UNSIGNED NULL,
  before_no VARCHAR(64) NULL,
  after_no VARCHAR(64) NULL,
  reason VARCHAR(500) NOT NULL,
  operator_id BIGINT UNSIGNED NOT NULL,
  operator_name VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_contract_event_order (order_id),
  FOREIGN KEY (order_id) REFERENCES crm_sales_order(id),
  FOREIGN KEY (before_contract_id) REFERENCES crm_contract(id),
  FOREIGN KEY (after_contract_id) REFERENCES crm_contract(id)
) ENGINE=InnoDB COMMENT='合同关联变更记录，不改变订单计价、库存或回款';
