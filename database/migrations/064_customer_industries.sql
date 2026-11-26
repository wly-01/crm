CREATE TABLE IF NOT EXISTS crm_customer_industry (
 name VARCHAR(100) NOT NULL PRIMARY KEY,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT IGNORE INTO crm_customer_industry(name) VALUES ('民宿运营'),('民宿'),('精品民宿'),('民宿管理公司');
INSERT IGNORE INTO crm_customer_industry(name) SELECT DISTINCT TRIM(industry) FROM crm_customer WHERE industry IS NOT NULL AND TRIM(industry)<>'' AND CHAR_LENGTH(TRIM(industry))<=100;
