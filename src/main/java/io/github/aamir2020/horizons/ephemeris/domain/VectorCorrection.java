package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Light-time and stellar-aberration correction applied to vectors.")
public enum VectorCorrection {
    NONE,
    LT,
    LT_PLUS_S
}
