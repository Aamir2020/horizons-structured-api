package io.github.aamir2020.horizons.ephemeris.validation;

import io.github.aamir2020.horizons.ephemeris.api.EpochRange;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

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
        return value.stop().isAfter(value.start()) && value.step().isPositive();
    }
}
