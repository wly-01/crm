package com.crm.customer;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ContactMapper {

    @Select("""
        SELECT c.id, c.customer_id AS customerId, cu.name AS customer,
               c.name, c.position, c.phone, c.email, c.is_main AS isMain
        FROM crm_contact c
        LEFT JOIN crm_customer cu ON cu.id = c.customer_id
        ORDER BY c.id DESC
        """)
    List<Contact> findAll();

    @Insert("""
        INSERT INTO crm_contact(customer_id, customer_name, name, position, phone, email, is_main)
        VALUES(#{customerId}, #{customer}, #{name}, #{position}, #{phone}, #{email}, #{isMain})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Contact contact);

    @Update("""
        UPDATE crm_contact SET customer_id=#{customerId}, customer_name=#{customer},
            name=#{name}, position=#{position}, phone=#{phone}, email=#{email}, is_main=#{isMain}
        WHERE id=#{id}
        """)
    void update(Contact contact);

    @Delete("DELETE FROM crm_contact WHERE id=#{id}")
    void delete(Long id);

    @Select("SELECT id FROM crm_contact WHERE id=#{id}")
    Long exists(Long id);

    @Select("SELECT name FROM crm_customer WHERE id=#{id}")
    String findCustomerName(Long id);
}
