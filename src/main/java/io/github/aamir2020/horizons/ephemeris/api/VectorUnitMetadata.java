package io.github.aamir2020.horizons.ephemeris.api;

import io.github.aamir2020.horizons.ephemeris.domain.DistanceUnit;
import io.github.aamir2020.horizons.ephemeris.domain.VelocityUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Units applying to every state in the response.")
public record VectorUnitMetadata(
        @NotNull DistanceUnit position,
        @NotNull VelocityUnit velocity,
        @NotNull DistanceUnit range,
        @NotNull VelocityUnit rangeRate) {
}
