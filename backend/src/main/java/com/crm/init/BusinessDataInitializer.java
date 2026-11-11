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
 * 初始化业务模块演示数据：线索、客户、商机、产品、合同、回款、审批、联系人、跟进。
 * 仅当对应表为空时执行，避免重复插入。数据与前端原有演示数据保持一致。
 */
@Component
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
        initOpportunities();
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
        insertPoolLead("南京华创电子", "华创电子股份", "13843214321", "展会", "无人跟进超期");
        insertPoolLead("武汉天成生物", "天成生物科技", "13687658765", "广告投放", "销售离职释放");
        insertPoolLead("西安云途物流", "云途物流集团", "13521092109", "官网咨询", "无人跟进超期");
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
        insertCustomer("恒瑞医疗集团", "医疗器械", "A", "陈经理", "13900000001", "林致远");
        insertCustomer("远洋物流股份", "物流运输", "A", "刘总", "13800000002", "王芳");
        insertCustomer("博雅教育科技", "教育服务", "B", "周老师", "13700000003", "赵强");
        insertCustomer("华创电子股份", "电子制造", "B", "吴经理", "13600000004", "林致远");
        insertCustomer("天成生物科技", "生物医药", "C", "郑总", "13500000005", "王芳");
        // 公海客户
        insertPoolCustomer("南京华创电子", "电子制造", "B", "跟进超期释放");
        insertPoolCustomer("武汉天成生物", "生物医药", "C", "销售离职释放");
        insertPoolCustomer("西安云途物流", "物流运输", "B", "跟进超期释放");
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
        if (!empty("crm_contact")) {
            insertContact("恒瑞医疗集团", "陈经理", "采购总监", "13900000001", "chen@hengrui.com", 1);
            insertContact("远洋物流股份", "刘总", "总经理", "13800000002", "liu@yuanyang.com", 1);
            insertContact("博雅教育科技", "周老师", "项目负责人", "13700000003", "zhou@boya.com", 0);
            insertContact("华创电子股份", "吴经理", "技术总监", "13600000004", "wu@huachuang.com", 1);
        }
        if (!empty("crm_follow")) {
            insertFollow("恒瑞医疗集团", "电话沟通", "林致远", "与陈经理沟通合同条款，对方对付款周期有异议，约定本周四进一步确认。");
            insertFollow("远洋物流股份", "上门拜访", "王芳", "汇报二期方案，客户整体满意，需补充成本明细后推进报价。");
            insertFollow("博雅教育科技", "线上会议", "赵强", "确认项目范围与预算，客户希望分期付款，进入合同草拟阶段。");
            insertFollow("华创电子股份", "微信沟通", "林致远", "发送产品资料与报价单，客户表示内部评估后回复。");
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

    private void initOpportunities() {
        if (!empty("crm_opportunity")) return;
        insertOpportunity("恒瑞医疗设备采购", "恒瑞医疗集团", "商务谈判", "180", 60, "林致远", "2026-12");
        insertOpportunity("远洋物流二期项目", "远洋物流股份", "方案报价", "220", 50, "王芳", "2026-12");
        insertOpportunity("博雅教育平台建设", "博雅教育科技", "需求确认", "95", 40, "赵强", "2027-01");
        insertOpportunity("华创电子产线改造", "华创电子股份", "初步接洽", "150", 20, "林致远", "2027-02");
        insertOpportunity("天成生物实验室系统", "天成生物科技", "赢单", "130", 100, "王芳", "2026-11");
    }

    private void insertOpportunity(String name, String customer, String stage, String amount, int probability, String owner, String expectTime) {
        Long customerId = findCustomerId(customer);
        jdbc.update("""
            INSERT INTO crm_opportunity(name, customer_id, customer_name, stage, amount, probability, owner_name, expect_time)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?)
            """, name, customerId, customer, stage, new java.math.BigDecimal(amount), probability, owner, expectTime);
    }

    private void initProducts() {
        if (!empty("crm_product")) return;
        insertProduct("CRM 企业版", "软件产品", "SW-CRM-001", "98000", "套", "在售");
        insertProduct("CRM 专业版", "软件产品", "SW-CRM-002", "58000", "套", "在售");
        insertProduct("数据采集终端", "硬件产品", "HW-TER-001", "3200", "台", "在售");
        insertProduct("实施部署服务", "服务", "SV-IMP-001", "15000", "人天", "在售");
        insertProduct("售后维保服务", "服务", "SV-MNT-001", "9800", "年", "在售");
    }

    private void insertProduct(String name, String category, String code, String price, String unit, String status) {
        jdbc.update("""
            INSERT INTO crm_product(name, category, code, price, unit, status)
            VALUES(?, ?, ?, ?, ?, ?)
            """, name, category, code, new java.math.BigDecimal(price), unit, status);
    }

    private void initContracts() {
        if (!empty("crm_contract")) return;
        insertContract("HT-2026-0088", "天成生物科技", "130", "执行中", "2026-11-02", "王芳");
        insertContract("HT-2026-0076", "博雅教育科技", "95", "待签署", null, "赵强");
        insertContract("HT-2026-0065", "远洋物流股份", "220", "执行中", "2026-10-18", "王芳");
        insertContract("HT-2026-0052", "恒瑞医疗集团", "180", "已完成", "2026-09-30", "林致远");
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
        insertPayment("HT-2026-0052", "恒瑞医疗集团", "180", "180", "已回款", "2026-11-30");
        insertPayment("HT-2026-0065", "远洋物流股份", "220", "110", "部分回款", "2026-12-15");
        insertPayment("HT-2026-0076", "博雅教育科技", "95", "0", "待回款", "2027-01-10");
        insertPayment("HT-2026-0048", "华创电子股份", "150", "90", "已逾期", "2026-10-20");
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
