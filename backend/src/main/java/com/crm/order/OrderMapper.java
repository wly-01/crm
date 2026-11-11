package com.crm.order;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OrderMapper {

    // ============ 产品 ============
    @Select("SELECT * FROM crm_product ORDER BY id DESC")
    List<Product> findAllProducts();

    @Select("SELECT * FROM crm_product WHERE id = #{id}")
    Product findProductById(Long id);

    @Insert("""
        INSERT INTO crm_product(name, category, code, price, unit, status)
        VALUES(#{name}, #{category}, #{code}, #{price}, #{unit}, #{status})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertProduct(Product p);

    @Update("""
        UPDATE crm_product SET name=#{name}, category=#{category}, code=#{code},
            price=#{price}, unit=#{unit}, status=#{status}
        WHERE id=#{id}
        """)
    void updateProduct(Product p);

    @Delete("DELETE FROM crm_product WHERE id=#{id}")
    void deleteProduct(Long id);

    // ============ 合同 ============
    @Select("""
        SELECT id, contract_no AS no, customer_id AS customerId, customer_name AS customer,
               amount, status, sign_date AS signDate, owner_id AS ownerId, owner_name AS owner,
               DATE_FORMAT(created_at,'%Y-%m-%d') AS createTime
        FROM crm_contract ORDER BY id DESC
        """)
    List<Contract> findAllContracts();

    @Select("""
        SELECT id, contract_no AS no, customer_id AS customerId, customer_name AS customer,
               amount, status, sign_date AS signDate, owner_id AS ownerId, owner_name AS owner,
               DATE_FORMAT(created_at,'%Y-%m-%d') AS createTime
        FROM crm_contract WHERE id = #{id}
        """)
    Contract findContractById(Long id);

    @Insert("""
        INSERT INTO crm_contract(contract_no, customer_id, customer_name, amount, status, sign_date, owner_id, owner_name)
        VALUES(#{no}, #{customerId}, #{customer}, #{amount}, #{status}, #{signDate}, #{ownerId}, #{owner})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertContract(Contract c);

    @Update("""
        UPDATE crm_contract SET contract_no=#{no}, customer_id=#{customerId}, customer_name=#{customer},
            amount=#{amount}, status=#{status}, sign_date=#{signDate}, owner_id=#{ownerId}, owner_name=#{owner}
        WHERE id=#{id}
        """)
    void updateContract(Contract c);

    @Delete("DELETE FROM crm_contract WHERE id=#{id}")
    void deleteContract(Long id);

    // ============ 回款 ============
    @Select("""
        SELECT id, contract_no AS contractNo, customer_name AS customer,
               total, received, status, due_date AS dueDate,
               DATE_FORMAT(created_at,'%Y-%m-%d') AS createTime
        FROM crm_payment ORDER BY id DESC
        """)
    List<Payment> findAllPayments();

    @Select("""
        SELECT id, contract_no AS contractNo, customer_name AS customer,
               total, received, status, due_date AS dueDate,
               DATE_FORMAT(created_at,'%Y-%m-%d') AS createTime
        FROM crm_payment WHERE id = #{id}
        """)
    Payment findPaymentById(Long id);

    @Insert("""
        INSERT INTO crm_payment(contract_no, customer_name, total, received, status, due_date)
        VALUES(#{contractNo}, #{customer}, #{total}, #{received}, #{status}, #{dueDate})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertPayment(Payment p);

    @Update("""
        UPDATE crm_payment SET contract_no=#{contractNo}, customer_name=#{customer},
            total=#{total}, received=#{received}, status=#{status}, due_date=#{dueDate}
        WHERE id=#{id}
        """)
    void updatePayment(Payment p);

    @Delete("DELETE FROM crm_payment WHERE id=#{id}")
    void deletePayment(Long id);
}
