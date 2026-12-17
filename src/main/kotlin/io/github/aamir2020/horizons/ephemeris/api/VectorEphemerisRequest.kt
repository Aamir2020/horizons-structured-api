package io.github.aamir2020.horizons.ephemeris.api

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits
import io.github.aamir2020.horizons.ephemeris.validation.ChronologicalEpochRange
import io.github.aamir2020.horizons.ephemeris.validation.ExactlyOneTimeSelection
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Duration
import java.time.Instant

@ExactlyOneTimeSelection
@Schema(description = "Parameters for a structured Cartesian vector ephemeris.")
data class VectorEphemerisRequest(
    @field:Valid
    @field:Schema(description = "Horizons target selector.")
    val target: TargetSelector,
    @field:Valid
    @field:Schema(description = "Horizons coordinate-center selector.")
    val center: CenterSelector,
    @field:Valid
    @field:Schema(description = "Uniform UTC epoch range. Mutually exclusive with epochs.")
    val epochRange: EpochRange? = null,
    @field:Size(min = 1, max = 10_000)
    @field:Schema(
        description = "Explicit UTC instants. Mutually exclusive with epochRange.",
        example = """["2027-01-01T00:00:00Z", "2027-01-01T01:00:00Z"]""",
    )
    val epochs: List<Instant>? = null,
    @field:Schema(description = "Coordinate reference frame.", defaultValue = "ICRF")
    val referenceFrame: ReferenceFrame = ReferenceFrame.ICRF,
    @field:Schema(description = "Coordinate reference plane.", defaultValue = "FRAME")
    val referencePlane: ReferencePlane = ReferencePlane.FRAME,
    @field:Schema(description = "Output distance and time units.", defaultValue = "KM_S")
    val units: VectorUnits = VectorUnits.KM_S,
    @field:Schema(description = "Vector correction mode.", defaultValue = "NONE")
    val correction: VectorCorrection = VectorCorrection.NONE,
)

@Schema(description = "A target identifier accepted by JPL Horizons.")
data class TargetSelector(
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "Horizons target ID or unambiguous command.", example = "499")
    val id: String,
)

@Schema(description = "A coordinate center accepted by JPL Horizons.")
data class CenterSelector(
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "Horizons center ID or site command.", example = "500@0")
    val id: String,
)

@ChronologicalEpochRange
@Schema(description = "A uniformly stepped UTC interval.")
data class EpochRange(
    @field:Schema(description = "Inclusive UTC start instant.", example = "2027-01-01T00:00:00Z")
    val start: Instant,
    @field:Schema(description = "Inclusive UTC stop instant.", example = "2027-01-02T00:00:00Z")
    val stop: Instant,
    @field:Schema(description = "Positive ISO-8601 duration.", example = "PT1H")
    val step: Duration,
)
