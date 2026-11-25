package com.crm.employee;

import com.crm.auth.UpdateProfileRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class ContactConsistencyTest {
    @Test void employeeAndProfileUseIdenticalContactRulesAndMessages() {
        try(var factory=Validation.buildDefaultValidatorFactory()) {
            var validator=factory.getValidator();
            for(String phone:List.of("123","13800000000","00000000000","")) {
                for(String email:List.of("bad","a@b","a@example.com","")) {
                    var employee=new EmployeeRequest("员工",null,phone,email,null,null,null,null,null,null,List.of(1L),1,"Test123");
                    var profile=new UpdateProfileRequest("员工",phone,email,null,null,null,null,null);
                    Set<String> employeeErrors=validator.validate(employee).stream().map(v->v.getPropertyPath()+":"+v.getMessage()).collect(Collectors.toSet());
                    Set<String> profileErrors=validator.validate(profile).stream().map(v->v.getPropertyPath()+":"+v.getMessage()).collect(Collectors.toSet());
                    assertEquals(employeeErrors,profileErrors);
                }
            }
        }
    }
}
