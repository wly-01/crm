package com.crm.lead;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface LeadMapper {
    @Update("UPDATE crm_lead SET converted_customer_id=#{customerId},converted_at=NOW() WHERE id=#{id}") void conversionLink(Long id,Long customerId);
    @Update("UPDATE crm_lead SET contacted_at=COALESCE(contacted_at,NOW()) WHERE id=#{id}") void markContacted(Long id);
    @Select("SELECT id,name FROM sys_employee WHERE department_id=(SELECT department_id FROM sys_employee WHERE id=#{employeeId}) AND id<>#{employeeId} AND status=1 AND employment_status=1 ORDER BY id")
    List<Assignee> colleagues(Long employeeId);
    @Select("SELECT id FROM crm_lead WHERE id=#{id} FOR UPDATE")
    Long lock(Long id);

    @Select("""
        SELECT DISTINCT e.id,e.name FROM sys_employee e
        JOIN sys_employee_role er ON er.employee_id=e.id
        JOIN sys_role r ON r.id=er.role_id AND r.status=1
        WHERE e.status=1 AND e.employment_status=1
          AND r.code IN ('ROLE_SALESPERSON','ROLE_SALES','ROLE_SALES_MANAGER') ORDER BY e.id
        """)
    List<Assignee> assignees();
    record Assignee(Long id,String name) {}

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName,
               (SELECT employee_no FROM sys_employee WHERE id=crm_lead.owner_id) AS ownerEmployeeNo, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i:%s') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS createTime
        FROM crm_lead WHERE in_pool=0 ORDER BY id DESC
        """)
    List<Lead> findAll();

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName,
               (SELECT employee_no FROM sys_employee WHERE id=crm_lead.owner_id) AS ownerEmployeeNo, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i:%s') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS createTime
        FROM crm_lead WHERE in_pool=1 ORDER BY enter_pool_time DESC
        """)
    List<Lead> findPool();

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName,
               (SELECT employee_no FROM sys_employee WHERE id=crm_lead.owner_id) AS ownerEmployeeNo, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i:%s') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS createTime
        FROM crm_lead WHERE id = #{id}
        """)
    Lead findById(Long id);

    @Insert("""
        INSERT INTO crm_lead(name, company, contact, source, status, owner_id, owner_name, remark, in_pool, enter_pool_time, pool_reason)
        VALUES(#{name}, #{company}, #{contact}, #{source}, #{status}, #{ownerId}, #{ownerName}, #{remark}, #{inPool}, #{enterPoolTime}, #{poolReason})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Lead lead);

    @Update("""
        UPDATE crm_lead SET name=#{name}, company=#{company}, contact=#{contact},
            source=#{source}, status=#{status}, owner_id=#{ownerId}, owner_name=#{ownerName},
            remark=#{remark}
        WHERE id=#{id}
        """)
    void update(Lead lead);

    @Delete("DELETE FROM crm_lead WHERE id=#{id}")
    void delete(Long id);

    // 线索池：转入/领取
    @Update("""
        UPDATE crm_lead SET in_pool=#{inPool}, enter_pool_time=#{enterPoolTime},
            pool_reason=#{poolReason}, owner_id=#{ownerId}, owner_name=#{ownerName}
        WHERE id=#{id}
        """)
    void updatePool(Lead lead);
}
