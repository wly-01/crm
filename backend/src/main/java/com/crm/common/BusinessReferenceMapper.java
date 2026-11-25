package com.crm.common;

import org.apache.ibatis.annotations.*;

@Mapper
public interface BusinessReferenceMapper {
    @Select("SELECT name FROM sys_employee WHERE id=#{id}")
    String employeeName(Long id);
    @Select("SELECT name FROM crm_customer WHERE id=#{id}")
    String customerName(Long id);
    @Select("SELECT COUNT(*) FROM crm_payment WHERE contract_no=#{no}")
    int paymentCount(String no);
    @Select("SELECT COUNT(*) FROM crm_contract WHERE contract_no=#{no}")
    int contractCount(String no);
}
