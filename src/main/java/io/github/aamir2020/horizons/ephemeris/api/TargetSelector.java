package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "A target identifier accepted by JPL Horizons.")
public record TargetSelector(
        @NotBlank
        @Size(max = 128)
        @Schema(description = "Horizons target ID or unambiguous command.", example = "499")
        String id) {
}
