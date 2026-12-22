package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Reference frame used for vector coordinates.")
public enum ReferenceFrame {
    ICRF,
    B1950
}
