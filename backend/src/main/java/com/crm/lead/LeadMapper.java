package com.crm.lead;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface LeadMapper {

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_lead WHERE in_pool=0 ORDER BY id DESC
        """)
    List<Lead> findAll();

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_lead WHERE in_pool=1 ORDER BY enter_pool_time DESC
        """)
    List<Lead> findPool();

    @Select("""
        SELECT id, name, company, contact, source, status, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason, remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_lead WHERE id = #{id}
        """)
    Lead findById(Long id);

    @Insert("""
        INSERT INTO crm_lead(name, company, contact, source, status, owner_id, owner_name, remark, in_pool)
        VALUES(#{name}, #{company}, #{contact}, #{source}, #{status}, #{ownerId}, #{ownerName}, #{remark}, #{inPool})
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
