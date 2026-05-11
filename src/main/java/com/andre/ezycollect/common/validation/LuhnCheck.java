package com.andre.ezycollect.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = LuhnCheckValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface LuhnCheck {
    String message() default "must pass the Luhn check";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
