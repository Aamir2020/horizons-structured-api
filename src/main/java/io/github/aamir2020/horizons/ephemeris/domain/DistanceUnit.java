package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Distance unit for position and range values.")
public enum DistanceUnit {
    KILOMETER,
    ASTRONOMICAL_UNIT
}
