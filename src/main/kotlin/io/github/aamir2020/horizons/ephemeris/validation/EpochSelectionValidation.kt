package io.github.aamir2020.horizons.ephemeris.validation

import io.github.aamir2020.horizons.ephemeris.api.EpochRange
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisRequest
import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ExactlyOneTimeSelectionValidator::class])
annotation class ExactlyOneTimeSelection(
    val message: String = "exactly one of epochRange or epochs must be provided",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class ExactlyOneTimeSelectionValidator : ConstraintValidator<ExactlyOneTimeSelection, VectorEphemerisRequest> {
    override fun isValid(
        value: VectorEphemerisRequest?,
        context: ConstraintValidatorContext,
    ): Boolean = value == null || ((value.epochRange != null) xor (value.epochs != null))
}

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ChronologicalEpochRangeValidator::class])
annotation class ChronologicalEpochRange(
    val message: String = "epochRange stop must be after start and step must be positive",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class ChronologicalEpochRangeValidator : ConstraintValidator<ChronologicalEpochRange, EpochRange> {
    override fun isValid(
        value: EpochRange?,
        context: ConstraintValidatorContext,
    ): Boolean =
        value == null ||
            (value.stop.isAfter(value.start) && !value.step.isZero && !value.step.isNegative)
}
