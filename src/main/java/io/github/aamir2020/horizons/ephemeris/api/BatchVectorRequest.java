package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class BatchVectorRequest extends VectorOptions {
    public static final int MAX_TARGETS = 10;

    @NotNull
    @Size(min = 1, max = MAX_TARGETS)
    @ArraySchema(minItems = 1, maxItems = MAX_TARGETS, schema = @Schema(implementation = TargetSelector.class))
    private List<@Valid @NotNull TargetSelector> targets;

    public List<TargetSelector> getTargets() {
        return targets;
    }

    public void setTargets(List<TargetSelector> targets) {
        this.targets = targets;
    }
}
