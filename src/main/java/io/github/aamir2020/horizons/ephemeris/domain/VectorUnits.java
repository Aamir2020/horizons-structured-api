package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Distance and time unit combination requested from Horizons.")
public enum VectorUnits {
    KM_S,
    AU_D,
    KM_D
}
