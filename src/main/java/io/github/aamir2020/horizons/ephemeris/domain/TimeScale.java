package io.github.aamir2020.horizons.ephemeris.domain;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Time scale associated with returned epochs.")
public enum TimeScale {
    UTC,
    TDB
}
