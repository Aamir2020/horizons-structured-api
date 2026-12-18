package io.github.aamir2020.horizons.horizons

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class HorizonsQueryMapper {
    fun toQueryParameters(request: HorizonsVectorRequest): Map<String, String> =
        buildMap {
            put("format", "json")
            put("COMMAND", request.target)
            put("OBJ_DATA", "NO")
            put("MAKE_EPHEM", "YES")
            put("EPHEM_TYPE", "VECTORS")
            put("CENTER", request.center)
            put("REF_SYSTEM", request.referenceFrame.toHorizonsValue())
            put("REF_PLANE", request.referencePlane.toHorizonsValue())
            put("OUT_UNITS", request.units.toHorizonsValue())
            put("VEC_CORR", request.correction.toHorizonsValue())
            put("VEC_TABLE", "3")
            put("CSV_FORMAT", "YES")
            put("VEC_LABELS", "NO")
            put("TIME_DIGITS", "FRACSEC")
            put("TIME_TYPE", "UT")

            when (val epochs = request.epochs) {
                is HorizonsEpochSelection.Range -> {
                    put("START_TIME", epochs.start.toHorizonsCalendarValue())
                    put("STOP_TIME", epochs.stop.toHorizonsCalendarValue())
                    put("STEP_SIZE", epochs.step.toHorizonsStep())
                }

                is HorizonsEpochSelection.Explicit -> {
                    put("TLIST", epochs.values.joinToString(",") { it.toHorizonsCalendarValue() })
                    put("TLIST_TYPE", "CAL")
                }
            }
        }

    private fun Instant.toHorizonsCalendarValue(): String = "'${HORIZONS_CALENDAR_FORMAT.format(this)}'"

    private fun Duration.toHorizonsStep(): String {
        require(nano == 0) { "Horizons range steps must use whole seconds" }

        val value =
            when {
                seconds % SECONDS_PER_DAY == 0L -> "${seconds / SECONDS_PER_DAY} d"
                seconds % SECONDS_PER_HOUR == 0L -> "${seconds / SECONDS_PER_HOUR} h"
                seconds % SECONDS_PER_MINUTE == 0L -> "${seconds / SECONDS_PER_MINUTE} m"
                else -> throw IllegalArgumentException("Horizons range steps must be whole minutes")
            }

        return "'$value'"
    }

    private fun ReferenceFrame.toHorizonsValue(): String = name

    private fun ReferencePlane.toHorizonsValue(): String =
        when (this) {
            ReferencePlane.ECLIPTIC -> "ECLIPTIC"
            ReferencePlane.FRAME -> "FRAME"
            ReferencePlane.BODY_EQUATOR -> "BODY EQUATOR"
        }

    private fun VectorUnits.toHorizonsValue(): String = name.replace('_', '-')

    private fun VectorCorrection.toHorizonsValue(): String =
        when (this) {
            VectorCorrection.NONE -> "NONE"
            VectorCorrection.LT -> "LT"
            VectorCorrection.LT_PLUS_S -> "LT+S"
        }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
        const val SECONDS_PER_HOUR = 60L * SECONDS_PER_MINUTE
        const val SECONDS_PER_DAY = 24L * SECONDS_PER_HOUR

        val HORIZONS_CALENDAR_FORMAT: DateTimeFormatter =
            DateTimeFormatter
                .ofPattern("uuuu-MMM-dd HH:mm:ss.SSS", Locale.ENGLISH)
                .withZone(ZoneOffset.UTC)
    }
}
