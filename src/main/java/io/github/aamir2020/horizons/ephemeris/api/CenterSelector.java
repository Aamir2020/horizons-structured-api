package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "A coordinate center accepted by JPL Horizons.")
public record CenterSelector(
        @NotBlank
        @Size(max = 128)
        @Schema(description = "Horizons center ID or site command.", example = "500@0")
        String id) {
}
