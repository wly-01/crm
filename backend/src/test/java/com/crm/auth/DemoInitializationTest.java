package com.crm.auth;

import com.crm.init.BusinessDataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DemoInitializationTest {
    @Test void existingBusinessTablesAreNotReseeded() {
        var jdbc=mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(),eq(Integer.class))).thenReturn(1);
        new BusinessDataInitializer(jdbc).run(new DefaultApplicationArguments());
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void normalStartupDoesNotRegisterDemoInitializer() {
        new ApplicationContextRunner().withBean(JdbcTemplate.class,()->mock(JdbcTemplate.class))
                .withUserConfiguration(BusinessDataInitializer.class)
                .run(context->org.junit.jupiter.api.Assertions.assertEquals(0,context.getBeansOfType(BusinessDataInitializer.class).size()));
    }
}
