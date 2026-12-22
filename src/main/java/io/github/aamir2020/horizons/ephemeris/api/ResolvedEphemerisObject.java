package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "An object identifier resolved by Horizons.")
public record ResolvedEphemerisObject(
        @NotNull @Schema(example = "499") String id,
        @NotNull @Schema(example = "Mars") String name) {
}
