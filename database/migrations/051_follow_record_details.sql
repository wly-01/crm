USE crm;
SET NAMES utf8mb4;
ALTER TABLE crm_follow
 ADD COLUMN lead_id BIGINT UNSIGNED NULL COMMENT '关联线索，与customer_id二选一',
 ADD COLUMN contact_person VARCHAR(100) NULL COMMENT '对接人姓名',
 ADD COLUMN follow_time DATETIME NULL COMMENT '实际沟通时间，区别于录入时间',
 ADD COLUMN result VARCHAR(30) NULL COMMENT '本次跟进结果',
 ADD INDEX idx_follow_lead_time(lead_id,follow_time),
 ADD INDEX idx_follow_customer_time(customer_id,follow_time);
UPDATE crm_follow SET follow_time=created_at WHERE follow_time IS NULL;
-- Historical results and contact names are unknown; preserve NULL instead of guessing.
CREATE TABLE IF NOT EXISTS crm_follow_plan (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 follow_id BIGINT UNSIGNED NOT NULL UNIQUE,
 assignee_id BIGINT UNSIGNED NOT NULL COMMENT '创建计划时目标负责人',
 due_at DATETIME NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT '待跟进',
 completed_at DATETIME NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX(status,due_at),
 FOREIGN KEY(follow_id) REFERENCES crm_follow(id),
 FOREIGN KEY(assignee_id) REFERENCES sys_employee(id)
) ENGINE=InnoDB COMMENT='跟进记录产生的下次跟进计划';
INSERT IGNORE INTO crm_follow_plan(follow_id,assignee_id,due_at)
SELECT f.id,c.owner_id,f.next_contact_at FROM crm_follow f JOIN crm_customer c ON c.id=f.customer_id
JOIN sys_employee e ON e.id=c.owner_id
WHERE f.next_contact_at IS NOT NULL AND (f.method IS NULL OR f.method<>'提醒调整');
