package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

@Schema(description = "Parameters for a structured Cartesian vector ephemeris.")
public final class VectorEphemerisRequest extends VectorOptions {
    @Valid
    @NotNull
    @Schema(description = "Horizons target selector.")
    private TargetSelector target;

    public VectorEphemerisRequest() {
    }

    public VectorEphemerisRequest(
            TargetSelector target,
            CenterSelector center,
            EpochRange epochRange,
            List<Instant> epochs) {
        this.target = target;
        setCenter(center);
        setEpochRange(epochRange);
        setEpochs(epochs);
    }

    public TargetSelector getTarget() {
        return target;
    }

    public void setTarget(TargetSelector target) {
        this.target = target;
    }
}
