package com.crm.common;
import com.crm.lead.LeadMapper;
import com.crm.customer.CustomerMapper;
import com.crm.approval.ApprovalMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional class DisplayTimeIntegrationTest {
 @Autowired JdbcTemplate db;@Autowired LeadMapper leads;@Autowired CustomerMapper customers;@Autowired ApprovalMapper approvals;
 @Test void displayedBusinessTimesPreserveOriginalSecondsAndNulls(){
  String key="TIME-"+UUID.randomUUID(),stamp="2026-11-24 10:12:37";
  db.update("INSERT INTO crm_lead(name,created_at,enter_pool_time) VALUES(?,?,?)",key,stamp,stamp);
  Long lid=db.queryForObject("SELECT id FROM crm_lead WHERE name=?",Long.class,key);
  assertEquals(stamp,leads.findById(lid).getCreateTime());assertEquals(stamp,leads.findById(lid).getEnterPoolTime());
  db.update("INSERT INTO crm_customer(name,created_at,last_follow_time) VALUES(?,?,?)",key,stamp,stamp);
  Long cid=db.queryForObject("SELECT id FROM crm_customer WHERE name=?",Long.class,key);
  assertEquals(stamp,customers.findById(cid).getCreateTime());assertEquals(stamp,customers.findById(cid).getLastFollow());assertNull(customers.findById(cid).getEnterPoolTime());
  db.update("INSERT INTO crm_approval(type,title,applicant,status,created_at) VALUES('报价审批',?,'时间格式验收','待审批',?)",key,stamp);
  Long aid=db.queryForObject("SELECT id FROM crm_approval WHERE title=?",Long.class,key);assertEquals(stamp,approvals.findById(aid).getApplyTime());
 }
}
