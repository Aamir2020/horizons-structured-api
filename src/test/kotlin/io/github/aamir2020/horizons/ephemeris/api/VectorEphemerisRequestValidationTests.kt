package io.github.aamir2020.horizons.ephemeris.api

import jakarta.validation.Validator
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
class VectorEphemerisRequestValidationTests(
    @Autowired private val validator: Validator,
) {
    private val start = Instant.parse("2027-01-01T00:00:00Z")
    private val stop = Instant.parse("2027-01-02T00:00:00Z")

    @Test
    fun `accepts an epoch range`() {
        val request = validRequest(epochRange = EpochRange(start, stop, Duration.ofHours(1)))

        assertTrue(validator.validate(request).isEmpty())
    }

    @Test
    fun `accepts explicit epochs`() {
        val request = validRequest(epochs = listOf(start, stop))

        assertTrue(validator.validate(request).isEmpty())
    }

    @Test
    fun `rejects both time selection forms`() {
        val request =
            validRequest(
                epochRange = EpochRange(start, stop, Duration.ofHours(1)),
                epochs = listOf(start),
            )

        val violations = validator.validate(request)

        assertEquals(1, violations.size)
        assertEquals("exactly one of epochRange or epochs must be provided", violations.single().message)
    }

    @Test
    fun `rejects a non-chronological epoch range`() {
        val request = validRequest(epochRange = EpochRange(stop, start, Duration.ZERO))

        val violations = validator.validate(request)

        assertEquals(1, violations.size)
        assertEquals(
            "epochRange stop must be after start and step must be positive",
            violations.single().message,
        )
    }

    private fun validRequest(
        epochRange: EpochRange? = null,
        epochs: List<Instant>? = null,
    ) = VectorEphemerisRequest(
        target = TargetSelector("499"),
        center = CenterSelector("500@0"),
        epochRange = epochRange,
        epochs = epochs,
    )
}
