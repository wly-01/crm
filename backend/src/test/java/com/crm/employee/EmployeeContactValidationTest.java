package com.crm.employee;

import com.crm.common.ExceptionHandlerAdvice;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EmployeeContactValidationTest {
    private EmployeeService service;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void setup() {
        service = mock(EmployeeService.class);
        mvc = MockMvcBuilders.standaloneSetup(new EmployeeController(service))
                .setControllerAdvice(new ExceptionHandlerAdvice()).build();
    }

    private Map<String, Object> request(String phone, String email) {
        var body = new HashMap<String, Object>();
        body.put("name", "校验测试员工");
        body.put("phone", phone);
        body.put("email", email);
        body.put("password", "Test123456");
        body.put("roleIds", List.of(1L));
        return body;
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123", "1380000000", "138000000000", "1380000000a", "138 0000000", "１３８００００００００", "00000000000", "12812345678", "20912345678", "13800000000 "})
    void invalidPhoneCannotReachWriteService(String phone) throws Exception {
        var content = json.writeValueAsString(request(phone, "staff@example.com"));
        mvc.perform(post("/api/employees").contentType("application/json").content(content))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(phone == null || phone.isBlank()
                        ? "请输入手机号" : "请输入正确的手机号码"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "staff@", "@example.com", "staff@example", "staff name@example.com", "staff@example..com"})
    void invalidEmailCannotReachWriteService(String email) throws Exception {
        var content = json.writeValueAsString(request("13800000000", email));
        mvc.perform(post("/api/employees").contentType("application/json").content(content))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("邮箱")));
        // Editing uses the same constraints, so invalid values cannot be reintroduced there.
        mvc.perform(put("/api/employees/1").contentType("application/json").content(content))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"staff@example.com", "staff+sales@example.com.cn"})
    void validContactAndOptionalEmailReachCreateService(String email) throws Exception {
        mvc.perform(post("/api/employees").contentType("application/json")
                        .content(json.writeValueAsString(request("13800000000", email))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(service).create(any(EmployeeRequest.class));
    }
}
