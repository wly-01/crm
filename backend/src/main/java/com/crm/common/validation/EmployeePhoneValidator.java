package com.crm.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class EmployeePhoneValidator implements ConstraintValidator<EmployeePhone, String> {
    private static final Pattern PHONE = Pattern.compile("1[3-9][0-9]{9}");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("请输入手机号").addConstraintViolation();
            return false;
        }
        return PHONE.matcher(value).matches();
    }
}
