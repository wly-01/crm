package com.crm.init;

import com.crm.auth.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 首次启动时初始化演示数据：部门、角色、权限关联、员工账号。
 * 仅当部门表为空时执行，避免重复插入。
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM sys_department", Integer.class);
        if (count != null && count > 0) {
            return; // 已有数据，跳过
        }

        // 1. 部门
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(NULL,'销售中心','林致远','DEPT_SALES',0)");
        Long salesCenter = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '销售一部','王芳','DEPT_SALES_1',0)", salesCenter);
        Long sales1 = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '销售二部','张三','DEPT_SALES_2',1)", salesCenter);
        Long sales2 = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(NULL,'运营中心','李娜','DEPT_OPS',1)");
        Long ops = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '市场部','李娜','DEPT_MARKET',0)", ops);
        Long market = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '客服部','刘芳','DEPT_SERVICE',1)", ops);
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(NULL,'职能中心','陈涛','DEPT_FUNC',2)");
        Long func = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '财务部','陈涛','DEPT_FINANCE',0)", func);
        Long finance = lastId();
        jdbc.update("INSERT INTO sys_department(parent_id,name,manager,code,sort_order) VALUES(?, '人事部','孙悦','DEPT_HR',1)", func);

        // 2. 角色
        jdbc.update("INSERT INTO sys_role(name,code,description,status) VALUES('系统管理员','ROLE_ADMIN','拥有系统全部权限',1)");
        Long roleAdmin = lastId();
        jdbc.update("INSERT INTO sys_role(name,code,description,status) VALUES('销售经理','ROLE_SALES_MANAGER','管理销售团队，查看部门数据',1)");
        Long roleManager = lastId();
        jdbc.update("INSERT INTO sys_role(name,code,description,status) VALUES('销售专员','ROLE_SALES','负责客户跟进与商机转化',1)");
        Long roleSales = lastId();
        jdbc.update("INSERT INTO sys_role(name,code,description,status) VALUES('市场专员','ROLE_MARKETING','负责线索获取与市场活动',1)");
        Long roleMarketing = lastId();
        jdbc.update("INSERT INTO sys_role(name,code,description,status) VALUES('财务专员','ROLE_FINANCE','负责回款与合同管理',1)");
        Long roleFinance = lastId();

        // 3. 角色权限：一级模块权限 code（授予该角色对应的一级模块）
        // 系统管理员：拥有全部（前端 hasPermission 对"系统管理员"直接放行，这里仍授予全部权限便于权限矩阵展示）
        grantModulePermissions(roleAdmin, List.of("dashboard","todo","clue","customer","opportunity","order","approval","data","target","setting"));
        grantModulePermissions(roleManager, List.of("dashboard","todo","clue","customer","opportunity","order","data","target"));
        grantModulePermissions(roleSales, List.of("dashboard","todo","clue","customer","opportunity","target"));
        grantModulePermissions(roleMarketing, List.of("dashboard","todo","clue","data","target"));
        grantModulePermissions(roleFinance, List.of("dashboard","order","approval","data","target"));

        // 4. 员工账号（密码统一 123456）
        insertEmployee("admin", "林致远", sales1, "销售总监", "13800000000", "lin@muan.com", "lin_zhiyuan", "男", "1988-05-12",
                List.of(roleAdmin, roleManager));
        insertEmployee("1001", "张三", sales2, "部门经理", "13900001111", "zhang@muan.com", "zhang_san", "男", "1990-08-20",
                List.of(roleManager));
        insertEmployee("1002", "王芳", sales1, "高级销售", "13700002222", "wang@muan.com", "wang_fang", "女", "1992-03-15",
                List.of(roleManager, roleMarketing));
        insertEmployee("1003", "赵强", sales2, "销售专员", "13600003333", "zhao@muan.com", "zhao_qiang", "男", "1995-11-02",
                List.of(roleSales));
        insertEmployee("1004", "李娜", market, "市场经理", "13500004444", "li@muan.com", "li_na", "女", "1991-07-08",
                List.of(roleMarketing));
        insertEmployee("1005", "陈涛", finance, "财务主管", "13300005555", "chen@muan.com", "chen_tao", "男", "1987-01-25",
                List.of(roleFinance));
    }

    private Long lastId() {
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // 授予角色某模块下的所有子权限
    private void grantModulePermissions(Long roleId, List<String> modules) {
        for (String module : modules) {
            List<Long> permIds = jdbc.queryForList(
                    "SELECT id FROM sys_permission WHERE code = ? OR code LIKE ?",
                    Long.class, module, module + ":%");
            for (Long permId : permIds) {
                jdbc.update("INSERT IGNORE INTO sys_role_permission(role_id, permission_id) VALUES(?, ?)", roleId, permId);
            }
        }
    }

    private void insertEmployee(String employeeNo, String name, Long departmentId, String position,
                                String mobile, String email, String wechat, String gender, String birth,
                                List<Long> roleIds) {
        String hash = PasswordUtil.encode("123456");
        jdbc.update("""
            INSERT INTO sys_employee(employee_no, username, password_hash, name, department_id,
                mobile, email, position, wechat, birth, gender, status, employment_status)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1)
            """, employeeNo, mobile, hash, name, departmentId, mobile, email, position, wechat, birth, gender);
        Long empId = lastId();
        for (Long roleId : roleIds) {
            jdbc.update("INSERT INTO sys_employee_role(employee_id, role_id) VALUES(?, ?)", empId, roleId);
        }
    }
}
