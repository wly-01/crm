USE crm;
SET NAMES utf8mb4;
CREATE TABLE crm_business_attachment (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 request_key VARCHAR(64) NOT NULL UNIQUE,
 business_type VARCHAR(20) NOT NULL,
 business_id BIGINT UNSIGNED NOT NULL,
 original_name VARCHAR(200) NOT NULL,
 media_type VARCHAR(80) NOT NULL,
 byte_size INT UNSIGNED NOT NULL,
 sha256 CHAR(64) NOT NULL,
 remark VARCHAR(300) NOT NULL DEFAULT '',
 status VARCHAR(20) NOT NULL DEFAULT '正常',
 uploaded_by BIGINT UNSIGNED NOT NULL,
 uploader_name VARCHAR(100) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 removed_by BIGINT UNSIGNED NULL,
 remover_name VARCHAR(100) NULL,
 removed_at DATETIME NULL,
 remove_reason VARCHAR(450) NULL,
 INDEX idx_attachment_business(business_type,business_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同、订单、物流和财务凭证附件；内容事务保存，禁止公开直链';
CREATE TABLE crm_attachment_chunk (
 attachment_id BIGINT UNSIGNED NOT NULL,
 chunk_no INT UNSIGNED NOT NULL,
 chunk_data MEDIUMBLOB NOT NULL,
 PRIMARY KEY(attachment_id,chunk_no),
 FOREIGN KEY(attachment_id) REFERENCES crm_business_attachment(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件按1MB分块，避免本地数据库4MB单包限制';
CREATE TABLE crm_attachment_event (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 attachment_id BIGINT UNSIGNED NOT NULL,
 action VARCHAR(30) NOT NULL,
 reason VARCHAR(450) NOT NULL,
 operator_id BIGINT UNSIGNED NOT NULL,
 operator_name VARCHAR(100) NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(attachment_id) REFERENCES crm_business_attachment(id),
 INDEX idx_attachment_event(attachment_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
