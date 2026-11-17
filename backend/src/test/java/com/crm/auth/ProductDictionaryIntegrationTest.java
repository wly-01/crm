package com.crm.auth;

import com.crm.order.*;
import com.crm.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProductDictionaryIntegrationTest {
    @Autowired OrderService service;
    String key() {return "T"+UUID.randomUUID().toString().replace("-","");}
    @Test void unitsShiftPositionsAndRejectDuplicateCode() {
        var first=service.createUnit(new ProductUnitRequest(key(),key(),null,"启用",null));
        var second=service.createUnit(new ProductUnitRequest(key(),key(),1,"启用",null));
        assertEquals(1,second.getSortOrder());
        var moved=service.updateUnit(first.getId(),new ProductUnitRequest(first.getName(),first.getCode(),1,"启用",null));
        assertEquals(1,moved.getSortOrder());
        var items=service.units();
        for(int i=0;i<items.size();i++) assertEquals(i+1,items.get(i).getSortOrder());
        assertThrows(BusinessException.class,()->service.createUnit(new ProductUnitRequest(key(),first.getCode().toLowerCase(),null,"启用",null)));
    }
    @Test void dictionaryRenameKeepsProductsLinkedAndCannotDeleteUsedEntry() {
        var category=service.createCategory(new ProductCategoryRequest(key(),key(),1,"启用",null));
        var unit=service.createUnit(new ProductUnitRequest(key(),key(),1,"启用",null));
        var product=service.createProduct(new ProductRequest(key(),category.getName(),key(),BigDecimal.ONE,unit.getName(),"在售",null));
        String categoryName=key(),unitName=key();
        service.updateCategory(category.getId(),new ProductCategoryRequest(categoryName,category.getCode(),2,"启用",null));
        service.updateUnit(unit.getId(),new ProductUnitRequest(unitName,unit.getCode(),2,"启用",null));
        assertEquals(categoryName,service.productDetail(product.getId()).getCategory());
        assertEquals(unitName,service.productDetail(product.getId()).getUnit());
        assertThrows(BusinessException.class,()->service.deleteCategory(category.getId()));
        assertThrows(BusinessException.class,()->service.deleteUnit(unit.getId()));
        service.deleteProduct(product.getId());
        service.deleteCategory(category.getId());service.deleteUnit(unit.getId());
        var categories=service.categories().stream().filter(x->x.getParentCode()==null).toList();
        for(int i=0;i<categories.size();i++) assertEquals(i+1,categories.get(i).getSortOrder());
    }
}
