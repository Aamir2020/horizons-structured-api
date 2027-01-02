package io.github.aamir2020.horizons.ephemeris.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.http.ProblemDetail;

public record BatchVectorResponse(List<Result> results) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Requested target with either its vector response or its individual problem detail.")
    public record Result(TargetSelector target, VectorEphemerisResponse response, ProblemDetail error) {
    }
}
