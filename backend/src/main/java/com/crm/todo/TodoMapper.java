package com.crm.todo;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface TodoMapper {
 @Select("SELECT id,name,company,status,owner_id,owner_name,created_at,enter_pool_time,in_pool FROM crm_lead WHERE status<>'已转化' ORDER BY id") List<Map<String,Object>> leads();
 @Select("SELECT r.*,o.order_no,o.customer_name,(SELECT MAX(e.created_at) FROM crm_order_return_event e WHERE e.return_id=r.id) stage_at FROM crm_order_return r JOIN crm_sales_order o ON o.id=r.order_id WHERE r.status IN('待审核','待收货','待退款') ORDER BY r.id") List<Map<String,Object>> returns();
 @Select("SELECT COUNT(*) FROM crm_follow WHERE owner_id=#{id} AND method<>'提醒调整' AND created_at>=CURDATE() AND created_at<DATE_ADD(CURDATE(),INTERVAL 1 DAY)") int followedToday(Long id);
}
