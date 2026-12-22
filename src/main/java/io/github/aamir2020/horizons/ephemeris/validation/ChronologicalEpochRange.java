package io.github.aamir2020.horizons.ephemeris.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ChronologicalEpochRangeValidator.class)
public @interface ChronologicalEpochRange {
    String message() default "epochRange stop must be after start and step must be positive";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
