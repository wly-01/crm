package com.crm.customer;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FollowMapper {

    @Select("""
        SELECT f.id, f.customer_id AS customerId, f.customer_name AS customer,
               f.method, f.content, f.owner_name AS owner,
               DATE_FORMAT(f.created_at,'%Y-%m-%d %H:%i') AS time
        FROM crm_follow f
        ORDER BY f.created_at DESC
        """)
    List<Follow> findAll();

    @Insert("""
        INSERT INTO crm_follow(customer_id, customer_name, method, content, owner_name)
        VALUES(#{customerId}, #{customer}, #{method}, #{content}, #{owner})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Follow follow);
}
