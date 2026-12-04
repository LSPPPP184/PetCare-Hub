package com.petcare.dto.validation;

import com.petcare.domain.PhoneNumber;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PhoneValidator implements ConstraintValidator<ValidPhone, String> {
    private boolean required;

    @Override public void initialize(ValidPhone constraint) { required = constraint.required(); }

    @Override public boolean isValid(String value, ConstraintValidatorContext context) {
        var error = PhoneNumber.validationError(value, required);
        if (error == null) return true;
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(error).addConstraintViolation();
        return false;
    }
}
