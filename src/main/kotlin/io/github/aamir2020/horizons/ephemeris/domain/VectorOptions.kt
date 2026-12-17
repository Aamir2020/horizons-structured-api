package io.github.aamir2020.horizons.ephemeris.domain

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Reference frame used for vector coordinates.")
enum class ReferenceFrame {
    ICRF,
    B1950,
}

@Schema(description = "Reference plane used for vector coordinates.")
enum class ReferencePlane {
    ECLIPTIC,
    FRAME,
    BODY_EQUATOR,
}

@Schema(description = "Distance and time unit combination requested from Horizons.")
enum class VectorUnits {
    KM_S,
    AU_D,
    KM_D,
}

@Schema(description = "Light-time and stellar-aberration correction applied to vectors.")
enum class VectorCorrection {
    NONE,
    LT,
    LT_PLUS_S,
}

@Schema(description = "Time scale associated with returned epochs.")
enum class TimeScale {
    UTC,
    TDB,
}

@Schema(description = "Distance unit for position and range values.")
enum class DistanceUnit {
    KILOMETER,
    ASTRONOMICAL_UNIT,
}

@Schema(description = "Velocity unit for velocity and range-rate values.")
enum class VelocityUnit {
    KILOMETERS_PER_SECOND,
    KILOMETERS_PER_DAY,
    ASTRONOMICAL_UNITS_PER_DAY,
}
