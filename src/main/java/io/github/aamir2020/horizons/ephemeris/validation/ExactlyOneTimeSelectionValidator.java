package io.github.aamir2020.horizons.ephemeris.validation;

import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ExactlyOneTimeSelectionValidator
        implements ConstraintValidator<ExactlyOneTimeSelection, VectorEphemerisRequest> {

    @Override
    public boolean isValid(
            VectorEphemerisRequest value,
            ConstraintValidatorContext context) {
        return value == null || (value.getEpochRange() != null) ^ (value.getEpochs() != null);
    }
}
