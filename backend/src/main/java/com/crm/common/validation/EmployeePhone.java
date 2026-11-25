package com.crm.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmployeePhoneValidator.class)
public @interface EmployeePhone {
    String message() default "请输入正确的手机号码";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
