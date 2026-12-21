package io.github.aamir2020.horizons.horizons;

import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class HorizonsQueryMapper {
    private static final long SECONDS_PER_MINUTE = 60L;
    private static final long SECONDS_PER_HOUR = 60L * SECONDS_PER_MINUTE;
    private static final long SECONDS_PER_DAY = 24L * SECONDS_PER_HOUR;
    private static final DateTimeFormatter HORIZONS_CALENDAR_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MMM-dd HH:mm:ss.SSS", Locale.ENGLISH)
                    .withZone(ZoneOffset.UTC);

    public Map<String, String> toQueryParameters(HorizonsVectorRequest request) {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("format", "json");
        parameters.put("COMMAND", request.target());
        parameters.put("OBJ_DATA", "NO");
        parameters.put("MAKE_EPHEM", "YES");
        parameters.put("EPHEM_TYPE", "VECTORS");
        parameters.put("CENTER", request.center());
        parameters.put("REF_SYSTEM", request.referenceFrame().name());
        parameters.put("REF_PLANE", toHorizonsValue(request.referencePlane()));
        parameters.put("OUT_UNITS", request.units().name().replace('_', '-'));
        parameters.put("VEC_CORR", toHorizonsValue(request.correction()));
        parameters.put("VEC_TABLE", "3");
        parameters.put("CSV_FORMAT", "YES");
        parameters.put("VEC_LABELS", "NO");
        parameters.put("TIME_DIGITS", "FRACSEC");
        parameters.put("TIME_TYPE", "UT");

        if (request.epochs() instanceof HorizonsEpochSelection.Range range) {
            parameters.put("START_TIME", toHorizonsCalendarValue(range.start()));
            parameters.put("STOP_TIME", toHorizonsCalendarValue(range.stop()));
            parameters.put("STEP_SIZE", toHorizonsStep(range.step()));
        } else if (request.epochs() instanceof HorizonsEpochSelection.Explicit explicit) {
            parameters.put(
                    "TLIST",
                    explicit.values().stream()
                            .map(HorizonsQueryMapper::toHorizonsCalendarValue)
                            .collect(Collectors.joining(",")));
            parameters.put("TLIST_TYPE", "CAL");
        }

        return Collections.unmodifiableMap(parameters);
    }

    private static String toHorizonsCalendarValue(Instant instant) {
        return "'" + HORIZONS_CALENDAR_FORMAT.format(instant) + "'";
    }

    private static String toHorizonsStep(Duration duration) {
        if (duration.getNano() != 0) {
            throw new IllegalArgumentException("Horizons range steps must use whole seconds");
        }

        long seconds = duration.getSeconds();
        String value;
        if (seconds % SECONDS_PER_DAY == 0L) {
            value = seconds / SECONDS_PER_DAY + " d";
        } else if (seconds % SECONDS_PER_HOUR == 0L) {
            value = seconds / SECONDS_PER_HOUR + " h";
        } else if (seconds % SECONDS_PER_MINUTE == 0L) {
            value = seconds / SECONDS_PER_MINUTE + " m";
        } else {
            throw new IllegalArgumentException("Horizons range steps must be whole minutes");
        }
        return "'" + value + "'";
    }

    private static String toHorizonsValue(ReferencePlane referencePlane) {
        return switch (referencePlane) {
            case ECLIPTIC -> "ECLIPTIC";
            case FRAME -> "FRAME";
            case BODY_EQUATOR -> "BODY EQUATOR";
        };
    }

    private static String toHorizonsValue(VectorCorrection correction) {
        return switch (correction) {
            case NONE -> "NONE";
            case LT -> "LT";
            case LT_PLUS_S -> "LT+S";
        };
    }
}
