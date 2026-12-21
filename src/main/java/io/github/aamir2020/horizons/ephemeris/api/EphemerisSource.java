package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Provenance for the ephemeris result.")
public record EphemerisSource(
        @NotNull @Schema(example = "JPL Horizons") String system,
        @NotNull @Schema(example = "1.3") String apiVersion) {
}
