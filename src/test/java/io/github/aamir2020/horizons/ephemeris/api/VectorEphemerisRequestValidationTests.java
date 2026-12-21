package io.github.aamir2020.horizons.ephemeris.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class VectorEphemerisRequestValidationTests {
    private final Instant start = Instant.parse("2027-01-01T00:00:00Z");
    private final Instant stop = Instant.parse("2027-01-02T00:00:00Z");

    @Autowired
    private Validator validator;

    @Test
    void acceptsAnEpochRange() {
        var request = validRequest(new EpochRange(start, stop, Duration.ofHours(1)), null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsExplicitEpochs() {
        var request = validRequest(null, List.of(start, stop));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsBothTimeSelectionForms() {
        var request = validRequest(
                new EpochRange(start, stop, Duration.ofHours(1)),
                List.of(start));

        Set<ConstraintViolation<VectorEphemerisRequest>> violations = validator.validate(request);

        assertEquals(1, violations.size());
        assertEquals(
                "exactly one of epochRange or epochs must be provided",
                violations.iterator().next().getMessage());
    }

    @Test
    void rejectsANonChronologicalEpochRange() {
        var request = validRequest(new EpochRange(stop, start, Duration.ZERO), null);

        Set<ConstraintViolation<VectorEphemerisRequest>> violations = validator.validate(request);

        assertEquals(1, violations.size());
        assertEquals(
                "epochRange stop must be after start and step must be positive",
                violations.iterator().next().getMessage());
    }

    private VectorEphemerisRequest validRequest(EpochRange epochRange, List<Instant> epochs) {
        return new VectorEphemerisRequest(
                new TargetSelector("499"),
                new CenterSelector("500@0"),
                epochRange,
                epochs);
    }
}
