package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Velocity unit for velocity and range-rate values.")
public enum VelocityUnit {
    KILOMETERS_PER_SECOND,
    KILOMETERS_PER_DAY,
    ASTRONOMICAL_UNITS_PER_DAY
}
