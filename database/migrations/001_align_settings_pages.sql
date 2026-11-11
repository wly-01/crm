-- Apply once to the original CRM schema. No existing columns are removed.
USE crm;

ALTER TABLE sys_department
  ADD COLUMN manager VARCHAR(100) NULL COMMENT '负责人姓名，与当前页面自由输入一致' AFTER name;

ALTER TABLE sys_employee
  ADD COLUMN position VARCHAR(100) NULL COMMENT '职务' AFTER email,
  ADD COLUMN wechat VARCHAR(100) NULL COMMENT '微信' AFTER position,
  ADD COLUMN birth DATE NULL COMMENT '出生日期' AFTER wechat,
  ADD COLUMN gender VARCHAR(2) NULL COMMENT '男、女，NULL为未填写' AFTER birth,
  ADD COLUMN remark VARCHAR(1000) NULL COMMENT '备注' AFTER gender,
  ADD COLUMN employment_status TINYINT NOT NULL DEFAULT 1 COMMENT '1在职 0离职，与账号状态分开' AFTER remark,
  ADD KEY idx_employee_name (name),
  ADD CONSTRAINT chk_employee_employment CHECK (employment_status IN (0,1)),
  ADD CONSTRAINT chk_employee_gender CHECK (gender IS NULL OR gender IN ('男','女'));

-- Preserve the original status=2 meaning for existing employees.
UPDATE sys_employee SET employment_status=0 WHERE status=2;
