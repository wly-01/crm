package com.crm.auth;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface LoginHistoryMapper {
 @Insert("INSERT INTO sys_login_event(employee_id,ip,browser,result) VALUES(#{employee},#{ip},#{browser},#{result})")
 void insert(Long employee,String ip,String browser,String result);
 @Select("SELECT COUNT(*) FROM sys_login_event WHERE employee_id=#{employee}") long count(Long employee);
 @Select("SELECT id,ip,browser,result,created_at FROM sys_login_event WHERE employee_id=#{employee} ORDER BY id DESC LIMIT 10 OFFSET #{offset}")
 List<Map<String,Object>> list(Long employee,int offset);
}
