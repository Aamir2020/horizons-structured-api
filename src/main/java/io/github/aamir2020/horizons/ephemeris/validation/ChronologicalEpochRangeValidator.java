package io.github.aamir2020.horizons.ephemeris.validation;

import io.github.aamir2020.horizons.ephemeris.api.EpochRange;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Duration;

public class ChronologicalEpochRangeValidator
        implements ConstraintValidator<ChronologicalEpochRange, EpochRange> {

    @Override
    public boolean isValid(EpochRange value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        if (value.start() == null || value.stop() == null || value.step() == null) {
            return true;
        }
        if (!value.stop().isAfter(value.start()) || !value.step().isPositive()) {
            return false;
        }
        if (value.step().getNano() != 0 || value.step().getSeconds() % 60 != 0) {
            return reject(context, "epochRange step must be a whole number of minutes");
        }
        Duration span = Duration.between(value.start(), value.stop());
        if (span.dividedBy(value.step()) >= 10_000) {
            return reject(context, "epochRange must contain at most 10,000 epochs");
        }
        return true;
    }

    private boolean reject(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
