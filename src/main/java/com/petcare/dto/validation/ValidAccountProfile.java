package com.petcare.dto.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented @Constraint(validatedBy = AccountProfileValidator.class)
@Target(ElementType.TYPE) @Retention(RetentionPolicy.RUNTIME)
public @interface ValidAccountProfile {
    String message() default "Thông tin hồ sơ không hợp lệ.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
