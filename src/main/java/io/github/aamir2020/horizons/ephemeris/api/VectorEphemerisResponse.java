package io.github.aamir2020.horizons.ephemeris.api;

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.TimeScale;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Schema(description = "A structured vector ephemeris returned from JPL Horizons.")
public record VectorEphemerisResponse(
        @NotNull ResolvedEphemerisObject target,
        @NotNull ResolvedEphemerisObject center,
        @NotNull ReferenceFrame referenceFrame,
        @NotNull ReferencePlane referencePlane,
        @NotNull TimeScale timeScale,
        @NotNull VectorCorrection correction,
        @NotNull VectorUnitMetadata units,
        @NotNull List<StateVector> states,
        @NotNull EphemerisSource source,
        List<String> warnings) {

    public VectorEphemerisResponse {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }

    public VectorEphemerisResponse(
            ResolvedEphemerisObject target,
            ResolvedEphemerisObject center,
            ReferenceFrame referenceFrame,
            ReferencePlane referencePlane,
            TimeScale timeScale,
            VectorCorrection correction,
            VectorUnitMetadata units,
            List<StateVector> states,
            EphemerisSource source) {
        this(
                target,
                center,
                referenceFrame,
                referencePlane,
                timeScale,
                correction,
                units,
                states,
                source,
                List.of());
    }
}
