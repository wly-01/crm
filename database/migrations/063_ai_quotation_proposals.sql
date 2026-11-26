USE crm;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS crm_ai_quote_proposal (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 session_id BIGINT UNSIGNED NOT NULL,
 turn_id BIGINT UNSIGNED NOT NULL,
 run_key VARCHAR(64) NOT NULL,
 request_hash CHAR(64) NOT NULL,
 request_json JSON NOT NULL,
 preview_json JSON NOT NULL,
 fingerprint CHAR(64) NOT NULL,
 version INT NOT NULL DEFAULT 1,
 status VARCHAR(16) NOT NULL DEFAULT 'pending',
 quotation_id BIGINT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_ai_quote_request(session_id,run_key,request_hash),
 KEY idx_ai_quote_session(session_id,id),
 CONSTRAINT fk_ai_quote_session FOREIGN KEY(session_id) REFERENCES crm_ai_session(id),
 CONSTRAINT fk_ai_quote_turn FOREIGN KEY(turn_id) REFERENCES crm_ai_turn(id)
) ENGINE=InnoDB;
