package com.crm.opportunity;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OpportunityMapper {

    @Select("""
        SELECT id, name, customer_id AS customerId, customer_name AS customer,
               stage, amount, probability, owner_id AS ownerId, owner_name AS owner,
               expect_time AS expectTime,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_opportunity ORDER BY id DESC
        """)
    List<Opportunity> findAll();

    @Select("""
        SELECT id, name, customer_id AS customerId, customer_name AS customer,
               stage, amount, probability, owner_id AS ownerId, owner_name AS owner,
               expect_time AS expectTime,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_opportunity WHERE id = #{id}
        """)
    Opportunity findById(Long id);

    @Insert("""
        INSERT INTO crm_opportunity(name, customer_id, customer_name, stage, amount, probability, owner_id, owner_name, expect_time)
        VALUES(#{name}, #{customerId}, #{customer}, #{stage}, #{amount}, #{probability}, #{ownerId}, #{owner}, #{expectTime})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Opportunity o);

    @Update("""
        UPDATE crm_opportunity SET name=#{name}, customer_id=#{customerId}, customer_name=#{customer},
            stage=#{stage}, amount=#{amount}, probability=#{probability},
            owner_id=#{ownerId}, owner_name=#{owner}, expect_time=#{expectTime}
        WHERE id=#{id}
        """)
    void update(Opportunity o);

    @Delete("DELETE FROM crm_opportunity WHERE id=#{id}")
    void delete(Long id);

    @Select("""
        SELECT stage AS name, COUNT(*) AS count, COALESCE(SUM(amount),0) AS amount
        FROM crm_opportunity GROUP BY stage
        """)
    List<StageStat> stageStats();
}
