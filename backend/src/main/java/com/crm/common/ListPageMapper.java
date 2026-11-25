package com.crm.common;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper public interface ListPageMapper {
 @SelectProvider(type=ListPageSql.class,method="count") long count(Map<String,Object> q);
 @SelectProvider(type=ListPageSql.class,method="rows") List<Map<String,Object>> rows(Map<String,Object> q);
}
