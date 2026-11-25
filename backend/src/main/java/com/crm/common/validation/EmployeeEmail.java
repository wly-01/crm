package com.crm.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Email(message = "邮箱格式不正确")
@Pattern(regexp = "^$|[^\\s@]+@[^\\s@]+\\.[^\\s@]+", message = "邮箱格式不正确，请输入如 name@example.com 的邮箱")
@Size(max = 254, message = "邮箱不能超过254字")
public @interface EmployeeEmail {
    String message() default "邮箱格式不正确";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
