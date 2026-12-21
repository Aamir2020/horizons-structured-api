package io.github.aamir2020.horizons.ephemeris.api;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits;
import io.github.aamir2020.horizons.ephemeris.validation.ExactlyOneTimeSelection;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

@ExactlyOneTimeSelection
@Schema(description = "Parameters for a structured Cartesian vector ephemeris.")
public final class VectorEphemerisRequest {
    @Valid
    @NotNull
    @Schema(description = "Horizons target selector.")
    private TargetSelector target;

    @Valid
    @NotNull
    @Schema(description = "Horizons coordinate-center selector.")
    private CenterSelector center;

    @Valid
    @Schema(description = "Uniform UTC epoch range. Mutually exclusive with epochs.")
    private EpochRange epochRange;

    @Size(min = 1, max = 10_000)
    @Schema(
            description = "Explicit UTC instants. Mutually exclusive with epochRange.",
            example = "[\"2027-01-01T00:00:00Z\", \"2027-01-01T01:00:00Z\"]")
    private List<@NotNull Instant> epochs;

    @Schema(description = "Coordinate reference frame.", defaultValue = "ICRF")
    private ReferenceFrame referenceFrame = ReferenceFrame.ICRF;

    @Schema(description = "Coordinate reference plane.", defaultValue = "FRAME")
    private ReferencePlane referencePlane = ReferencePlane.FRAME;

    @Schema(description = "Output distance and time units.", defaultValue = "KM_S")
    private VectorUnits units = VectorUnits.KM_S;

    @Schema(description = "Vector correction mode.", defaultValue = "NONE")
    private VectorCorrection correction = VectorCorrection.NONE;

    public VectorEphemerisRequest() {
    }

    public VectorEphemerisRequest(
            TargetSelector target,
            CenterSelector center,
            EpochRange epochRange,
            List<Instant> epochs) {
        this.target = target;
        this.center = center;
        this.epochRange = epochRange;
        setEpochs(epochs);
    }

    public TargetSelector getTarget() {
        return target;
    }

    public void setTarget(TargetSelector target) {
        this.target = target;
    }

    public CenterSelector getCenter() {
        return center;
    }

    public void setCenter(CenterSelector center) {
        this.center = center;
    }

    public EpochRange getEpochRange() {
        return epochRange;
    }

    public void setEpochRange(EpochRange epochRange) {
        this.epochRange = epochRange;
    }

    public List<Instant> getEpochs() {
        return epochs;
    }

    public void setEpochs(List<Instant> epochs) {
        this.epochs = epochs == null ? null : List.copyOf(epochs);
    }

    public ReferenceFrame getReferenceFrame() {
        return referenceFrame;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setReferenceFrame(ReferenceFrame referenceFrame) {
        this.referenceFrame = referenceFrame;
    }

    public ReferencePlane getReferencePlane() {
        return referencePlane;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setReferencePlane(ReferencePlane referencePlane) {
        this.referencePlane = referencePlane;
    }

    public VectorUnits getUnits() {
        return units;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setUnits(VectorUnits units) {
        this.units = units;
    }

    public VectorCorrection getCorrection() {
        return correction;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setCorrection(VectorCorrection correction) {
        this.correction = correction;
    }
}
