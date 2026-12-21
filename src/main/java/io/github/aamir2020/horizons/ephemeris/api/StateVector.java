package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Cartesian position and velocity at one epoch.")
public record StateVector(
        @Schema(
                description = "Calendar epoch expressed in the response timeScale.",
                example = "2027-01-01T00:00:00.000")
        @NotNull String epoch,
        @Schema(description = "Julian date in the response timeScale.", example = "2461406.5")
        @NotNull BigDecimal julianDate,
        @NotNull CartesianVector position,
        @NotNull CartesianVector velocity,
        @Schema(description = "Target-to-center distance, in units.range.", nullable = true)
        BigDecimal range,
        @Schema(description = "Target-to-center radial rate, in units.rangeRate.", nullable = true)
        BigDecimal rangeRate) {
}
