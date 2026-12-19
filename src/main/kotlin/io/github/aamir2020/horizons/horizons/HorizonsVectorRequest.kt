package io.github.aamir2020.horizons.horizons

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits
import java.time.Duration
import java.time.Instant

data class HorizonsVectorRequest(
    val target: String,
    val center: String,
    val epochs: HorizonsEpochSelection,
    val referenceFrame: ReferenceFrame = ReferenceFrame.ICRF,
    val referencePlane: ReferencePlane = ReferencePlane.FRAME,
    val units: VectorUnits = VectorUnits.KM_S,
    val correction: VectorCorrection = VectorCorrection.NONE,
) {
    init {
        require(target.isNotBlank()) { "target must not be blank" }
        require(center.isNotBlank()) { "center must not be blank" }
    }
}

sealed interface HorizonsEpochSelection {
    data class Range(
        val start: Instant,
        val stop: Instant,
        val step: Duration,
    ) : HorizonsEpochSelection {
        init {
            require(stop.isAfter(start)) { "stop must be after start" }
            require(!step.isZero && !step.isNegative) { "step must be positive" }
        }
    }

    data class Explicit(
        val values: List<Instant>,
    ) : HorizonsEpochSelection {
        init {
            require(values.isNotEmpty()) { "at least one epoch is required" }
            require(values.size <= MAX_EXPLICIT_EPOCHS) { "at most 10,000 epochs are supported" }
        }
    }
}

private const val MAX_EXPLICIT_EPOCHS = 10_000
