USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_contract_approval_state (
 contract_id BIGINT UNSIGNED PRIMARY KEY,status VARCHAR(20) NOT NULL DEFAULT '未提交',approved_fingerprint VARCHAR(64) NULL,
 FOREIGN KEY(contract_id) REFERENCES crm_contract(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS crm_contract_approval (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,contract_id BIGINT UNSIGNED NOT NULL,applicant_id BIGINT UNSIGNED NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '审批中',current_step INT NOT NULL DEFAULT 1,steps JSON NOT NULL,
 fingerprint VARCHAR(64) NOT NULL,snapshot JSON NOT NULL,rule_snapshot JSON NOT NULL,reason VARCHAR(500) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX(contract_id),FOREIGN KEY(contract_id) REFERENCES crm_contract(id)
) ENGINE=InnoDB COMMENT='合同独立审批流程，保存提交时合同内容与节点';
INSERT IGNORE INTO crm_approval_rule(business_type,stages) VALUES('CONTRACT',JSON_ARRAY(JSON_OBJECT('role','MANAGER','minAmount',0),JSON_OBJECT('role','DIRECTOR','minAmount',100000)));
