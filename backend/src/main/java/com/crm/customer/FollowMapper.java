package com.crm.customer;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FollowMapper {

    @Select("""
        SELECT f.id, f.customer_id AS customerId, f.customer_name AS customer,
               f.lead_id AS leadId,l.name AS `lead`,f.contact_person AS contactPerson,
               f.follow_time AS followTime,f.result,f.next_contact_at AS nextContactAt,f.owner_id AS ownerId,
               f.method, f.content, f.owner_name AS owner,
               DATE_FORMAT(COALESCE(f.follow_time,f.created_at),'%Y-%m-%d %H:%i:%s') AS time
        FROM crm_follow f LEFT JOIN crm_lead l ON l.id=f.lead_id
        ORDER BY COALESCE(f.follow_time,f.created_at) DESC,f.id DESC
        """)
    List<Follow> findAll();

    @Insert("""
        INSERT INTO crm_follow(customer_id, customer_name, method, content, owner_name,owner_id,lead_id,contact_person,follow_time,result,next_contact_at)
        VALUES(#{customerId}, #{customer}, #{method}, #{content}, #{owner},#{ownerId},#{leadId},#{contactPerson},#{followTime},#{result},#{nextContactAt})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Follow follow);
    @Select("SELECT COUNT(*) FROM crm_follow WHERE lead_id=#{id}") int leadHistory(Long id);
    @Update("UPDATE crm_follow SET customer_id=#{customer},customer_name=#{name} WHERE lead_id=#{lead} AND customer_id IS NULL") void inheritLeadFollows(Long lead,Long customer,String name);
    @Select("SELECT id,name,owner_id,status,in_pool FROM crm_lead WHERE id=#{id} FOR UPDATE") java.util.Map<String,Object> lockLead(Long id);
    @Select("SELECT id,name,owner_id,status,in_pool FROM crm_lead WHERE id=#{id}") java.util.Map<String,Object> lead(Long id);
    @Select("SELECT name FROM sys_employee WHERE id=#{id} AND status=1 AND employment_status=1") String employeeName(Long id);
    @Insert("INSERT INTO crm_follow_plan(follow_id,assignee_id,due_at) VALUES(#{followId},#{owner},#{due})") void plan(Long followId,Long owner,java.time.LocalDateTime due);
    @Update("UPDATE crm_follow_plan p JOIN crm_follow f ON f.id=p.follow_id SET p.status='已完成',p.completed_at=NOW() WHERE p.status='待跟进' AND ((#{customer} IS NOT NULL AND f.customer_id=#{customer}) OR (#{lead} IS NOT NULL AND f.lead_id=#{lead})) AND COALESCE(f.follow_time,f.created_at)<=#{time}") void completePlans(Long customer,Long lead,java.time.LocalDateTime time);
    @Update("UPDATE crm_customer SET last_follow_time=(SELECT MAX(COALESCE(follow_time,created_at)) FROM crm_follow WHERE customer_id=#{id} AND (method IS NULL OR method<>'提醒调整')) WHERE id=#{id}") void touchCustomer(Long id);
    @Update("UPDATE crm_lead SET status=CASE WHEN status='新线索' THEN '已联系' ELSE status END,contacted_at=COALESCE(contacted_at,#{time}) WHERE id=#{id}") void touchLead(Long id,java.time.LocalDateTime time);
    @Select("SELECT p.*,f.customer_id,f.lead_id,f.content,CASE WHEN f.customer_id IS NOT NULL THEN c.name ELSE l.name END target_name,CASE WHEN f.customer_id IS NOT NULL THEN c.owner_id ELSE l.owner_id END current_owner,e.name owner_name,c.in_pool customer_pool,l.in_pool lead_pool,l.status lead_status FROM crm_follow_plan p JOIN crm_follow f ON f.id=p.follow_id LEFT JOIN crm_customer c ON c.id=f.customer_id LEFT JOIN crm_lead l ON l.id=f.lead_id LEFT JOIN sys_employee e ON e.id=CASE WHEN f.customer_id IS NOT NULL THEN c.owner_id ELSE l.owner_id END WHERE p.status='待跟进' ORDER BY p.due_at,p.id") List<java.util.Map<String,Object>> plans();
}
