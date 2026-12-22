package io.github.aamir2020.horizons.horizons;

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits;

public record HorizonsVectorRequest(
        String target,
        String center,
        HorizonsEpochSelection epochs,
        ReferenceFrame referenceFrame,
        ReferencePlane referencePlane,
        VectorUnits units,
        VectorCorrection correction) {

    public HorizonsVectorRequest {
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("target must not be blank");
        }
        if (center == null || center.isBlank()) {
            throw new IllegalArgumentException("center must not be blank");
        }
        if (epochs == null) {
            throw new IllegalArgumentException("epochs must not be null");
        }
        referenceFrame = referenceFrame == null ? ReferenceFrame.ICRF : referenceFrame;
        referencePlane = referencePlane == null ? ReferencePlane.FRAME : referencePlane;
        units = units == null ? VectorUnits.KM_S : units;
        correction = correction == null ? VectorCorrection.NONE : correction;
    }

    public HorizonsVectorRequest(
            String target,
            String center,
            HorizonsEpochSelection epochs) {
        this(
                target,
                center,
                epochs,
                ReferenceFrame.ICRF,
                ReferencePlane.FRAME,
                VectorUnits.KM_S,
                VectorCorrection.NONE);
    }
}
