package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Reference plane used for vector coordinates.")
public enum ReferencePlane {
    ECLIPTIC,
    FRAME,
    BODY_EQUATOR
}
