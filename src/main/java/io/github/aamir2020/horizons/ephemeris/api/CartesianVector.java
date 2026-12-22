package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Three-dimensional Cartesian components.")
public record CartesianVector(@NotNull BigDecimal x, @NotNull BigDecimal y, @NotNull BigDecimal z) {
}
