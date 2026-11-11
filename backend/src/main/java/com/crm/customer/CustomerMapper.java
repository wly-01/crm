package com.crm.customer;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface CustomerMapper {

    @Select("""
        SELECT id, name, industry, level, contact, phone, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason,
               DATE_FORMAT(last_follow_time,'%Y-%m-%d %H:%i') AS lastFollow,
               remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_customer WHERE in_pool=0 ORDER BY id DESC
        """)
    List<Customer> findAll();

    @Select("""
        SELECT id, name, industry, level, contact, phone, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason,
               DATE_FORMAT(last_follow_time,'%Y-%m-%d %H:%i') AS lastFollow,
               remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_customer WHERE in_pool=1 ORDER BY enter_pool_time DESC
        """)
    List<Customer> findPool();

    @Select("""
        SELECT id, name, industry, level, contact, phone, owner_id AS ownerId,
               owner_name AS ownerName, in_pool AS inPool,
               DATE_FORMAT(enter_pool_time,'%Y-%m-%d %H:%i') AS enterPoolTime,
               pool_reason AS poolReason,
               DATE_FORMAT(last_follow_time,'%Y-%m-%d %H:%i') AS lastFollow,
               remark,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createTime
        FROM crm_customer WHERE id = #{id}
        """)
    Customer findById(Long id);

    @Insert("""
        INSERT INTO crm_customer(name, industry, level, contact, phone, owner_id, owner_name, remark, in_pool)
        VALUES(#{name}, #{industry}, #{level}, #{contact}, #{phone}, #{ownerId}, #{ownerName}, #{remark}, #{inPool})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Customer c);

    @Update("""
        UPDATE crm_customer SET name=#{name}, industry=#{industry}, level=#{level},
            contact=#{contact}, phone=#{phone}, owner_id=#{ownerId}, owner_name=#{ownerName},
            remark=#{remark}
        WHERE id=#{id}
        """)
    void update(Customer c);

    @Delete("DELETE FROM crm_customer WHERE id=#{id}")
    void delete(Long id);

    @Update("""
        UPDATE crm_customer SET in_pool=#{inPool}, enter_pool_time=#{enterPoolTime},
            pool_reason=#{poolReason}, owner_id=#{ownerId}, owner_name=#{ownerName}
        WHERE id=#{id}
        """)
    void updatePool(Customer c);

    @Update("UPDATE crm_customer SET last_follow_time=NOW() WHERE id=#{id}")
    void touchFollow(Long id);
}
