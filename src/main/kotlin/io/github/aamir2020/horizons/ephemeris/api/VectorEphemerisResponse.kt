package io.github.aamir2020.horizons.ephemeris.api

import io.github.aamir2020.horizons.ephemeris.domain.DistanceUnit
import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane
import io.github.aamir2020.horizons.ephemeris.domain.TimeScale
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection
import io.github.aamir2020.horizons.ephemeris.domain.VelocityUnit
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "A structured vector ephemeris returned from JPL Horizons.")
data class VectorEphemerisResponse(
    val target: ResolvedEphemerisObject,
    val center: ResolvedEphemerisObject,
    val referenceFrame: ReferenceFrame,
    val referencePlane: ReferencePlane,
    val timeScale: TimeScale,
    val correction: VectorCorrection,
    val units: VectorUnitMetadata,
    val states: List<StateVector>,
    val source: EphemerisSource,
    val warnings: List<String> = emptyList(),
)

@Schema(description = "An object identifier resolved by Horizons.")
data class ResolvedEphemerisObject(
    @field:Schema(example = "499")
    val id: String,
    @field:Schema(example = "Mars")
    val name: String,
)

@Schema(description = "Units applying to every state in the response.")
data class VectorUnitMetadata(
    val position: DistanceUnit,
    val velocity: VelocityUnit,
    val range: DistanceUnit,
    val rangeRate: VelocityUnit,
)

@Schema(description = "Cartesian position and velocity at one epoch.")
data class StateVector(
    @field:Schema(
        description = "Calendar epoch expressed in the response timeScale.",
        example = "2027-01-01T00:00:00.000",
    )
    val epoch: String,
    @field:Schema(description = "Julian date in the response timeScale.", example = "2461406.5")
    val julianDate: BigDecimal,
    val position: CartesianVector,
    val velocity: CartesianVector,
    @field:Schema(description = "Target-to-center distance, in units.range.", nullable = true)
    val range: BigDecimal?,
    @field:Schema(description = "Target-to-center radial rate, in units.rangeRate.", nullable = true)
    val rangeRate: BigDecimal?,
)

@Schema(description = "Three-dimensional Cartesian components.")
data class CartesianVector(
    val x: BigDecimal,
    val y: BigDecimal,
    val z: BigDecimal,
)

@Schema(description = "Provenance for the ephemeris result.")
data class EphemerisSource(
    @field:Schema(example = "JPL Horizons")
    val system: String,
    @field:Schema(example = "1.3")
    val apiVersion: String,
)
