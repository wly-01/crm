package com.crm.order;

import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface ContractOrderMapper {
    @Select("SELECT * FROM crm_contract WHERE id=#{id} FOR UPDATE")
    Map<String,Object> lockContract(Long id);
    @Select("SELECT * FROM crm_contract WHERE id=#{id}")
    Map<String,Object> contract(Long id);
    @Select("SELECT * FROM crm_contract WHERE customer_id=#{customerId} ORDER BY id DESC")
    List<Map<String,Object>> contracts(Long customerId);
    @Select("SELECT * FROM crm_sales_order WHERE id=#{id} FOR UPDATE")
    Map<String,Object> lockOrder(Long id);
    @Select("SELECT contract_id FROM crm_order_contract WHERE order_id=#{id}")
    Long contractId(Long id);
    @Insert("INSERT INTO crm_order_contract(order_id,contract_id,operator_id) VALUES(#{order},#{contract},#{actor}) ON DUPLICATE KEY UPDATE contract_id=VALUES(contract_id),operator_id=VALUES(operator_id)")
    void link(Long order, Long contract, Long actor);
    @Delete("DELETE FROM crm_order_contract WHERE order_id=#{order}")
    void unlink(Long order);
    @Update("UPDATE crm_sales_order SET request_json=JSON_SET(request_json,'$.contractId',#{contract}) WHERE id=#{order}")
    void snapshot(Long order, Long contract);
    @Insert("INSERT INTO crm_order_contract_event(order_id,before_contract_id,after_contract_id,before_no,after_no,reason,operator_id,operator_name) VALUES(#{order},#{before},#{after},#{beforeNo},#{afterNo},#{reason},#{actor},(SELECT name FROM sys_employee WHERE id=#{actor}))")
    void event(Long order,Long before,Long after,String beforeNo,String afterNo,String reason,Long actor);
    @Select("SELECT * FROM crm_order_contract_event WHERE order_id=#{order} ORDER BY id DESC")
    List<Map<String,Object>> events(Long order);
    @Select("SELECT (SELECT COUNT(*) FROM crm_order_contract WHERE contract_id=#{contract})+(SELECT COUNT(*) FROM crm_order_contract_event WHERE before_contract_id=#{contract} OR after_contract_id=#{contract})")
    int references(Long contract);
    @Select("SELECT o.* FROM crm_order_contract l JOIN crm_order_financial o ON o.id=l.order_id WHERE l.contract_id=#{contract} ORDER BY o.id DESC")
    List<Map<String,Object>> orders(Long contract);
}
