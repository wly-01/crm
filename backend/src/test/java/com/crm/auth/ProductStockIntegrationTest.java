package com.crm.auth;

import com.crm.order.*;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProductStockIntegrationTest {
    @Autowired OrderService service;
    @Autowired Validator validator;
    ProductRequest request(String code, Integer stock) {
        return new ProductRequest("库存测试产品","其他",code,BigDecimal.TEN,"件","在售",stock);
    }
    @Test void openingStockAndPriceOnlyUpdatesPreserveStockAndExistingStockRequiresApproval() {
        String code=UUID.randomUUID().toString();
        var product=service.createProduct(request(code,300));
        assertEquals(300,service.productDetail(product.getId()).getStock());
        service.updateProduct(product.getId(),request(code,null));
        assertEquals(300,service.productDetail(product.getId()).getStock());
        assertThrows(com.crm.common.BusinessException.class,()->service.updateProduct(product.getId(),request(code,0)));
        assertEquals(300,service.productDetail(product.getId()).getStock());
        assertEquals(300,service.products(code,null).get(0).getStock());
    }
    @Test void distinguishesUnknownStockAndRejectsNegativeValues() {
        var product=service.createProduct(request(UUID.randomUUID().toString(),null));
        assertNull(product.getStock());
        assertFalse(validator.validate(request("negative",-1)).isEmpty());
    }
}
