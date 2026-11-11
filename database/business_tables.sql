-- 业务模块建表脚本：线索、客户、商机、订单、审批
-- 执行前需已创建 sys_department / sys_employee（用于外键）
USE crm;

-- ============ 线索 ============
CREATE TABLE IF NOT EXISTS crm_lead (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(200) NOT NULL COMMENT '线索名称',
  company VARCHAR(200) NULL COMMENT '公司名称',
  contact VARCHAR(100) NULL COMMENT '联系方式',
  source VARCHAR(50) NULL COMMENT '来源',
  status VARCHAR(20) NOT NULL DEFAULT '新线索' COMMENT '新线索/已联系/已转化',
  owner_id BIGINT UNSIGNED NULL COMMENT '负责人(员工)',
  owner_name VARCHAR(100) NULL COMMENT '负责人姓名(冗余)',
  in_pool TINYINT NOT NULL DEFAULT 0 COMMENT '是否在线索池',
  enter_pool_time DATETIME NULL COMMENT '进入线索池时间',
  pool_reason VARCHAR(200) NULL COMMENT '进入线索池原因',
  remark VARCHAR(1000) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_lead_status (status),
  KEY idx_lead_pool (in_pool),
  KEY idx_lead_owner (owner_id)
) ENGINE=InnoDB COMMENT='销售线索';

-- ============ 客户 ============
CREATE TABLE IF NOT EXISTS crm_customer (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(200) NOT NULL COMMENT '客户名称',
  industry VARCHAR(100) NULL,
  level VARCHAR(10) NULL COMMENT 'A/B/C',
  contact VARCHAR(100) NULL,
  phone VARCHAR(50) NULL,
  owner_id BIGINT UNSIGNED NULL,
  owner_name VARCHAR(100) NULL,
  in_pool TINYINT NOT NULL DEFAULT 0 COMMENT '是否在公海',
  enter_pool_time DATETIME NULL,
  pool_reason VARCHAR(200) NULL,
  last_follow_time DATETIME NULL,
  remark VARCHAR(1000) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_customer_level (level),
  KEY idx_customer_pool (in_pool),
  KEY idx_customer_owner (owner_id)
) ENGINE=InnoDB COMMENT='客户';

-- ============ 联系人 ============
CREATE TABLE IF NOT EXISTS crm_contact (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  customer_id BIGINT UNSIGNED NOT NULL,
  customer_name VARCHAR(200) NULL,
  name VARCHAR(100) NOT NULL,
  position VARCHAR(100) NULL,
  phone VARCHAR(50) NULL,
  email VARCHAR(254) NULL,
  is_main TINYINT NOT NULL DEFAULT 0 COMMENT '是否主要联系人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_contact_customer (customer_id),
  CONSTRAINT fk_contact_customer FOREIGN KEY (customer_id) REFERENCES crm_customer(id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='联系人';

-- ============ 跟进记录 ============
CREATE TABLE IF NOT EXISTS crm_follow (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  customer_id BIGINT UNSIGNED NULL,
  customer_name VARCHAR(200) NULL,
  method VARCHAR(50) NULL COMMENT '电话沟通/上门拜访/线上会议/微信沟通',
  content VARCHAR(2000) NULL,
  owner_name VARCHAR(100) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_follow_customer (customer_id)
) ENGINE=InnoDB COMMENT='跟进记录';

-- ============ 商机 ============
CREATE TABLE IF NOT EXISTS crm_opportunity (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(200) NOT NULL COMMENT '商机名称',
  customer_id BIGINT UNSIGNED NULL,
  customer_name VARCHAR(200) NULL,
  stage VARCHAR(20) NOT NULL DEFAULT '初步接洽' COMMENT '初步接洽/需求确认/方案报价/商务谈判/赢单/输单',
  amount DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '预计金额(万元)',
  probability INT NULL COMMENT '赢单率',
  owner_id BIGINT UNSIGNED NULL,
  owner_name VARCHAR(100) NULL,
  expect_time VARCHAR(20) NULL COMMENT '预计成交月份',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_opp_stage (stage),
  KEY idx_opp_owner (owner_id)
) ENGINE=InnoDB COMMENT='商机';

-- ============ 产品 ============
CREATE TABLE IF NOT EXISTS crm_product (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(200) NOT NULL,
  category VARCHAR(50) NULL COMMENT '软件产品/硬件产品/服务',
  code VARCHAR(64) NULL,
  price DECIMAL(15,2) NOT NULL DEFAULT 0,
  unit VARCHAR(20) NULL,
  status VARCHAR(20) NOT NULL DEFAULT '在售' COMMENT '在售/下架',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_code (code)
) ENGINE=InnoDB COMMENT='产品';

-- ============ 合同 ============
CREATE TABLE IF NOT EXISTS crm_contract (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  contract_no VARCHAR(64) NOT NULL,
  customer_id BIGINT UNSIGNED NULL,
  customer_name VARCHAR(200) NULL,
  amount DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '合同金额(万元)',
  status VARCHAR(20) NOT NULL DEFAULT '待签署' COMMENT '待签署/执行中/已完成/已终止',
  sign_date VARCHAR(20) NULL,
  owner_id BIGINT UNSIGNED NULL,
  owner_name VARCHAR(100) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_contract_no (contract_no)
) ENGINE=InnoDB COMMENT='合同';

-- ============ 回款 ============
CREATE TABLE IF NOT EXISTS crm_payment (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  contract_no VARCHAR(64) NOT NULL,
  customer_name VARCHAR(200) NULL,
  total DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '应收金额(万元)',
  received DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '已回款(万元)',
  status VARCHAR(20) NOT NULL DEFAULT '待回款' COMMENT '待回款/部分回款/已回款/已逾期',
  due_date VARCHAR(20) NULL COMMENT '应回款日',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_payment_contract (contract_no)
) ENGINE=InnoDB COMMENT='回款';

-- ============ 审批 ============
CREATE TABLE IF NOT EXISTS crm_approval (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  type VARCHAR(50) NOT NULL COMMENT '合同审批/费用审批/折扣审批',
  title VARCHAR(300) NOT NULL,
  applicant VARCHAR(100) NULL,
  status VARCHAR(20) NOT NULL DEFAULT '审批中' COMMENT '审批中/已通过/已驳回',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_approval_status (status)
) ENGINE=InnoDB COMMENT='审批';
