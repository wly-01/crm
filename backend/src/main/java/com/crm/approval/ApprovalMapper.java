package com.crm.approval;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ApprovalMapper {

    @Select("""
        SELECT id, type, title, applicant, status,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS applyTime
        FROM crm_approval ORDER BY id DESC
        """)
    List<Approval> findAll();

    @Select("""
        SELECT id, type, title, applicant, status,
               DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS applyTime
        FROM crm_approval WHERE id = #{id}
        """)
    Approval findById(Long id);

    @Insert("""
        INSERT INTO crm_approval(type, title, applicant, status)
        VALUES(#{type}, #{title}, #{applicant}, #{status})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Approval a);

    @Update("UPDATE crm_approval SET status=#{status} WHERE id=#{id}")
    void updateStatus(Long id, String status);
}
