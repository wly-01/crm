package com.crm.order;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OrderMapper {
    @Select("SELECT id,name,code,sort_order AS sortOrder,status,remark,parent_code AS parentCode,attributes FROM crm_product_category ORDER BY sort_order,id FOR UPDATE")
    List<ProductCategory> lockCategories();
    @Select("SELECT id,name,code,sort_order AS sortOrder,status,remark FROM crm_product_unit ORDER BY sort_order,id FOR UPDATE")
    List<ProductUnit> lockUnits();
    @Update("UPDATE crm_product SET category=#{newName} WHERE category=#{oldName}")
    void renameCategory(String oldName,String newName);
    @Update("UPDATE crm_product SET unit=#{newName} WHERE unit=#{oldName}")
    void renameUnit(String oldName,String newName);

    // ============ 产品 ============
    @Select("SELECT * FROM crm_product ORDER BY id DESC")
    List<Product> findAllProducts();

    @Select("SELECT * FROM crm_product WHERE id = #{id}")
    Product findProductById(Long id);

    @Insert("""
        INSERT INTO crm_product(name, category, code, price, unit, status, stock,spec,brand,material,color,source,sort_order,remark,attributes,packings)
        VALUES(#{name}, #{category}, #{code}, #{price}, #{unit}, #{status}, #{stock},#{spec},#{brand},#{material},#{color},#{source},#{sortOrder},#{remark},#{attributes},#{packings})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertProduct(Product p);

    @Update("""
        UPDATE crm_product SET name=#{name}, category=#{category}, code=#{code},
            price=#{price}, unit=#{unit}, status=#{status}, spec=COALESCE(#{spec},spec),brand=COALESCE(#{brand},brand),material=COALESCE(#{material},material),color=COALESCE(#{color},color),source=COALESCE(#{source},source),sort_order=COALESCE(#{sortOrder},sort_order),remark=COALESCE(#{remark},remark),attributes=COALESCE(#{attributes},attributes),packings=COALESCE(#{packings},packings)
        WHERE id=#{id}
        """)
    void updateProduct(Product p);

    @Select("SELECT (SELECT COUNT(*) FROM crm_order_item WHERE product_id=#{id})+(SELECT COUNT(*) FROM crm_bundle WHERE JSON_CONTAINS(items,JSON_OBJECT('productId',#{id})))+(SELECT COUNT(*) FROM crm_repurchase_plan WHERE product_id=#{id})")
    int productOrderReferences(Long id);

    @Delete("DELETE FROM crm_product WHERE id=#{id}")
    void deleteProduct(Long id);

    // ============ 产品分类 ============
    @Select("SELECT id, name, code, sort_order AS sortOrder, status, remark,parent_code AS parentCode,attributes FROM crm_product_category ORDER BY sort_order ASC, id ASC")
    List<ProductCategory> findAllCategories();

    @Select("SELECT id, name, code, sort_order AS sortOrder, status, remark,parent_code AS parentCode,attributes FROM crm_product_category WHERE id = #{id}")
    ProductCategory findCategoryById(Long id);

    @Insert("""
        INSERT INTO crm_product_category(name, code, sort_order, status, remark,parent_code,attributes)
        VALUES(#{name}, #{code}, #{sortOrder}, #{status}, #{remark},#{parentCode},#{attributes})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertCategory(ProductCategory c);

    @Update("""
        UPDATE crm_product_category SET name=#{name}, code=#{code}, sort_order=#{sortOrder},
            status=#{status}, remark=#{remark},parent_code=#{parentCode},attributes=#{attributes}
        WHERE id=#{id}
        """)
    void updateCategory(ProductCategory c);

    @Delete("DELETE FROM crm_product_category WHERE id=#{id}")
    void deleteCategory(Long id);

    @Select("SELECT COUNT(*) FROM crm_product WHERE category = #{name}")
    int countProductByCategory(String name);

    // ============ 产品单位 ============
    @Select("SELECT id, name, code, sort_order AS sortOrder, status, remark FROM crm_product_unit ORDER BY sort_order ASC, id ASC")
    List<ProductUnit> findAllUnits();

    @Select("SELECT id, name, code, sort_order AS sortOrder, status, remark FROM crm_product_unit WHERE id = #{id}")
    ProductUnit findUnitById(Long id);

    @Insert("""
        INSERT INTO crm_product_unit(name, code, sort_order, status, remark)
        VALUES(#{name}, #{code}, #{sortOrder}, #{status}, #{remark})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertUnit(ProductUnit u);

    @Update("""
        UPDATE crm_product_unit SET name=#{name}, code=#{code}, sort_order=#{sortOrder},
            status=#{status}, remark=#{remark}
        WHERE id=#{id}
        """)
    void updateUnit(ProductUnit u);

    @Delete("DELETE FROM crm_product_unit WHERE id=#{id}")
    void deleteUnit(Long id);

    @Select("SELECT COUNT(*) FROM crm_product WHERE unit = #{name}")
    int countProductByUnit(String name);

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
               (SELECT r.order_id FROM crm_order_receipt r WHERE r.active_legacy_id=crm_payment.id LIMIT 1) AS linkedOrderId,
               DATE_FORMAT(created_at,'%Y-%m-%d') AS createTime
        FROM crm_payment ORDER BY id DESC
        """)
    List<Payment> findAllPayments();

    @Select("""
        SELECT id, contract_no AS contractNo, customer_name AS customer,
               total, received, status, due_date AS dueDate,
               (SELECT r.order_id FROM crm_order_receipt r WHERE r.active_legacy_id=crm_payment.id LIMIT 1) AS linkedOrderId,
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
