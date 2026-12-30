package io.github.aamir2020.horizons.ephemeris.validation;

import io.github.aamir2020.horizons.ephemeris.api.VectorOptions;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ExactlyOneTimeSelectionValidator
        implements ConstraintValidator<ExactlyOneTimeSelection, VectorOptions> {

    @Override
    public boolean isValid(
            VectorOptions value,
            ConstraintValidatorContext context) {
        return value == null || (value.getEpochRange() != null) ^ (value.getEpochs() != null);
    }
}
