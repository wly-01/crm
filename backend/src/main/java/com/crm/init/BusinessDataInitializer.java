package com.crm.init;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 初始化业务模块演示数据：线索、客户、产品、合同、回款、审批、联系人、跟进。
 * 仅在显式开启 crm.demo-data.enabled 且对应表为空时插入演示数据。
 */
@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="crm.demo-data.enabled",havingValue="true")
@RequiredArgsConstructor
@Order(2)
public class BusinessDataInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        initLeads();
        initCustomers();
        initContactsAndFollows();
        initProducts();
        initContracts();
        initPayments();
        initApprovals();
    }

    private boolean empty(String table) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null || count == 0;
    }

    private void initLeads() {
        if (!empty("crm_lead")) return;
        insertLead("深圳云启科技", "云启科技有限公司", "13812345678", "官网咨询", "新线索", "林致远");
        insertLead("杭州数联信息", "数联信息技术", "13656785678", "展会", "已联系", "王芳");
        insertLead("广州卓远制造", "卓远制造集团", "13590129012", "转介绍", "已联系", "赵强");
        insertLead("成都睿联网络", "睿联网络科技", "13734563456", "广告投放", "已转化", "林致远");
        insertLead("上海明辉贸易", "明辉贸易有限公司", "13978907890", "官网咨询", "新线索", "王芳");
        // 线索池
        insertPoolLead("南京山居民宿管理有限公司", "莫干山竹隐民宿有限公司", "13843214321", "展会", "无人跟进超期");
        insertPoolLead("武汉湖畔民宿运营有限公司", "厦门海屿民宿管理有限公司", "13687658765", "广告投放", "销售离职释放");
        insertPoolLead("西安长安里民宿管理有限公司", "云途物流集团", "13521092109", "官网咨询", "无人跟进超期");
    }

    private void insertLead(String name, String company, String contact, String source, String status, String owner) {
        jdbc.update("""
            INSERT INTO crm_lead(name, company, contact, source, status, owner_name, in_pool)
            VALUES(?, ?, ?, ?, ?, ?, 0)
            """, name, company, contact, source, status, owner);
    }

    private void insertPoolLead(String name, String company, String contact, String source, String reason) {
        jdbc.update("""
            INSERT INTO crm_lead(name, company, contact, source, status, in_pool, enter_pool_time, pool_reason)
            VALUES(?, ?, ?, ?, '新线索', 1, DATE_SUB(NOW(), INTERVAL 3 DAY), ?)
            """, name, company, contact, source, reason);
    }

    private void initCustomers() {
        if (!empty("crm_customer")) return;
        insertCustomer("杭州栖山民宿管理有限公司", "民宿运营", "A", "陈经理", "13900000001", "林致远");
        insertCustomer("大理云舍民宿运营有限公司", "民宿运营", "A", "刘总", "13800000002", "王芳");
        insertCustomer("丽江拾光民宿管理有限公司", "民宿运营", "B", "周老师", "13700000003", "赵强");
        insertCustomer("莫干山竹隐民宿有限公司", "民宿运营", "B", "吴经理", "13600000004", "林致远");
        insertCustomer("厦门海屿民宿管理有限公司", "民宿运营", "C", "郑总", "13500000005", "王芳");
        // 公海客户
        insertPoolCustomer("南京山居民宿管理有限公司", "民宿运营", "B", "跟进超期释放");
        insertPoolCustomer("武汉湖畔民宿运营有限公司", "民宿运营", "C", "销售离职释放");
        insertPoolCustomer("西安长安里民宿管理有限公司", "民宿运营", "B", "跟进超期释放");
    }

    private void insertCustomer(String name, String industry, String level, String contact, String phone, String owner) {
        jdbc.update("""
            INSERT INTO crm_customer(name, industry, level, contact, phone, owner_name, in_pool, last_follow_time)
            VALUES(?, ?, ?, ?, ?, ?, 0, DATE_SUB(NOW(), INTERVAL 1 DAY))
            """, name, industry, level, contact, phone, owner);
    }

    private void insertPoolCustomer(String name, String industry, String level, String reason) {
        jdbc.update("""
            INSERT INTO crm_customer(name, industry, level, in_pool, enter_pool_time, pool_reason)
            VALUES(?, ?, ?, 1, DATE_SUB(NOW(), INTERVAL 2 DAY), ?)
            """, name, industry, level, reason);
    }

    private void initContactsAndFollows() {
        if (empty("crm_contact")) {
            insertContact("杭州栖山民宿管理有限公司", "陈经理", "采购总监", "13900000001", "chen@hengrui.com", 1);
            insertContact("大理云舍民宿运营有限公司", "刘总", "总经理", "13800000002", "liu@yuanyang.com", 1);
            insertContact("丽江拾光民宿管理有限公司", "周老师", "项目负责人", "13700000003", "zhou@boya.com", 0);
            insertContact("莫干山竹隐民宿有限公司", "吴经理", "技术总监", "13600000004", "wu@huachuang.com", 1);
        }
        if (empty("crm_follow")) {
            insertFollow("杭州栖山民宿管理有限公司", "电话沟通", "林致远", "与陈经理沟通合同条款，对方对付款周期有异议，约定本周四进一步确认。");
            insertFollow("大理云舍民宿运营有限公司", "上门拜访", "王芳", "汇报二期方案，客户整体满意，需补充成本明细后推进报价。");
            insertFollow("丽江拾光民宿管理有限公司", "线上会议", "赵强", "确认项目范围与预算，客户希望分期付款，进入合同草拟阶段。");
            insertFollow("莫干山竹隐民宿有限公司", "微信沟通", "林致远", "发送产品资料与报价单，客户表示内部评估后回复。");
        }
    }

    private void insertContact(String customerName, String name, String position, String phone, String email, int isMain) {
        Long customerId = findCustomerId(customerName);
        jdbc.update("""
            INSERT INTO crm_contact(customer_id, customer_name, name, position, phone, email, is_main)
            VALUES(?, ?, ?, ?, ?, ?, ?)
            """, customerId, customerName, name, position, phone, email, isMain);
    }

    private void insertFollow(String customerName, String method, String owner, String content) {
        Long customerId = findCustomerId(customerName);
        jdbc.update("""
            INSERT INTO crm_follow(customer_id, customer_name, method, content, owner_name)
            VALUES(?, ?, ?, ?, ?)
            """, customerId, customerName, method, content, owner);
    }

    private void initProducts() {
        if (!empty("crm_product")) return;
        insertProduct("一次性防滑拖鞋", "一次性拖鞋", "MS-TX-001", "1.80", "双", "在售");
        insertProduct("一次性软毛牙刷套装", "一次性牙刷", "MS-YS-001", "1.20", "套", "在售");
        insertProduct("一次性洗漱用品套装", "洗漱用品", "MS-XS-001", "3.50", "套", "在售");
        insertProduct("纯棉床单四件套", "床上用品", "MS-CP-001", "168.00", "套", "在售");
        insertProduct("可机洗防螨枕芯", "床上用品", "MS-ZX-001", "39.00", "只", "在售");
    }

    private void insertProduct(String name, String category, String code, String price, String unit, String status) {
        jdbc.update("""
            INSERT INTO crm_product(name, category, code, price, unit, status)
            VALUES(?, ?, ?, ?, ?, ?)
            """, name, category, code, new java.math.BigDecimal(price), unit, status);
    }

    private void initContracts() {
        if (!empty("crm_contract")) return;
        insertContract("HT-2026-0088", "厦门海屿民宿管理有限公司", "130", "执行中", "2026-11-02", "王芳");
        insertContract("HT-2026-0076", "丽江拾光民宿管理有限公司", "95", "待签署", null, "赵强");
        insertContract("HT-2026-0065", "大理云舍民宿运营有限公司", "220", "执行中", "2026-10-18", "王芳");
        insertContract("HT-2026-0052", "杭州栖山民宿管理有限公司", "180", "已完成", "2026-09-30", "林致远");
    }

    private void insertContract(String no, String customer, String amount, String status, String signDate, String owner) {
        Long customerId = findCustomerId(customer);
        jdbc.update("""
            INSERT INTO crm_contract(contract_no, customer_id, customer_name, amount, status, sign_date, owner_name)
            VALUES(?, ?, ?, ?, ?, ?, ?)
            """, no, customerId, customer, new java.math.BigDecimal(amount), status, signDate, owner);
    }

    private void initPayments() {
        if (!empty("crm_payment")) return;
        insertPayment("HT-2026-0052", "杭州栖山民宿管理有限公司", "180", "180", "已回款", "2026-11-30");
        insertPayment("HT-2026-0065", "大理云舍民宿运营有限公司", "220", "110", "部分回款", "2026-12-15");
        insertPayment("HT-2026-0076", "丽江拾光民宿管理有限公司", "95", "0", "待回款", "2027-01-10");
        insertPayment("HT-2026-0048", "莫干山竹隐民宿有限公司", "150", "90", "已逾期", "2026-10-20");
    }

    private void insertPayment(String contractNo, String customer, String total, String received, String status, String dueDate) {
        jdbc.update("""
            INSERT INTO crm_payment(contract_no, customer_name, total, received, status, due_date)
            VALUES(?, ?, ?, ?, ?, ?)
            """, contractNo, customer, new java.math.BigDecimal(total), new java.math.BigDecimal(received), status, dueDate);
    }

    private void initApprovals() {
        if (!empty("crm_approval")) return;
        insertApproval("合同审批", "博雅教育平台建设采购合同审批", "赵强", "审批中");
        insertApproval("费用审批", "销售一部 11 月差旅费用报销", "林致远", "审批中");
        insertApproval("合同审批", "远洋物流二期合同补充协议", "王芳", "已通过");
        insertApproval("折扣审批", "恒瑞医疗订单特殊折扣申请", "林致远", "已通过");
        insertApproval("费用审批", "市场部展会参展费用申请", "王芳", "已驳回");
    }

    private void insertApproval(String type, String title, String applicant, String status) {
        jdbc.update("""
            INSERT INTO crm_approval(type, title, applicant, status)
            VALUES(?, ?, ?, ?)
            """, type, title, applicant, status);
    }

    private Long findCustomerId(String name) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM crm_customer WHERE name = ? LIMIT 1", Long.class, name);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
