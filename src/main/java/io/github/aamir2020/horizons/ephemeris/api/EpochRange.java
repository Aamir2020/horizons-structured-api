package io.github.aamir2020.horizons.ephemeris.api;

import io.github.aamir2020.horizons.ephemeris.validation.ChronologicalEpochRange;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.Instant;

@ChronologicalEpochRange
@Schema(description = "A uniformly stepped UTC interval with at most 10,000 epochs.")
public record EpochRange(
        @NotNull
        @Schema(description = "Inclusive UTC start instant.", example = "2027-01-01T00:00:00Z")
        Instant start,
        @NotNull
        @Schema(description = "Inclusive UTC stop instant.", example = "2027-01-02T00:00:00Z")
        Instant stop,
        @NotNull
        @Schema(description = "Positive ISO-8601 duration in whole minutes.", example = "PT1H")
        Duration step) {
}
