package io.github.aamir2020.horizons.horizons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HorizonsQueryMapperTests {
    private static final Set<String> ALLOWED_RANGE_PARAMETERS = Set.of(
            "format",
            "COMMAND",
            "OBJ_DATA",
            "MAKE_EPHEM",
            "EPHEM_TYPE",
            "CENTER",
            "REF_SYSTEM",
            "REF_PLANE",
            "OUT_UNITS",
            "VEC_CORR",
            "VEC_TABLE",
            "CSV_FORMAT",
            "VEC_LABELS",
            "TIME_DIGITS",
            "TIME_TYPE",
            "START_TIME",
            "STOP_TIME",
            "STEP_SIZE");
    private static final Set<String> ALLOWED_EXPLICIT_PARAMETERS = Set.of(
            "format",
            "COMMAND",
            "OBJ_DATA",
            "MAKE_EPHEM",
            "EPHEM_TYPE",
            "CENTER",
            "REF_SYSTEM",
            "REF_PLANE",
            "OUT_UNITS",
            "VEC_CORR",
            "VEC_TABLE",
            "CSV_FORMAT",
            "VEC_LABELS",
            "TIME_DIGITS",
            "TIME_TYPE",
            "TLIST",
            "TLIST_TYPE");

    private final HorizonsQueryMapper mapper = new HorizonsQueryMapper();
    private final Instant start = Instant.parse("2027-01-01T00:00:00Z");
    private final Instant stop = Instant.parse("2027-01-02T00:00:00Z");

    @Test
    void mapsARangeRequestToAllowListedVectorParameters() {
        var parameters = mapper.toQueryParameters(new HorizonsVectorRequest(
                "499",
                "500@0",
                new HorizonsEpochSelection.Range(start, stop, Duration.ofHours(1)),
                ReferenceFrame.B1950,
                ReferencePlane.BODY_EQUATOR,
                VectorUnits.AU_D,
                VectorCorrection.LT_PLUS_S));

        assertEquals(ALLOWED_RANGE_PARAMETERS, parameters.keySet());
        assertEquals("VECTORS", parameters.get("EPHEM_TYPE"));
        assertEquals("YES", parameters.get("CSV_FORMAT"));
        assertEquals("3", parameters.get("VEC_TABLE"));
        assertEquals("B1950", parameters.get("REF_SYSTEM"));
        assertEquals("BODY EQUATOR", parameters.get("REF_PLANE"));
        assertEquals("AU-D", parameters.get("OUT_UNITS"));
        assertEquals("LT+S", parameters.get("VEC_CORR"));
        assertEquals("'2027-Jan-01 00:00:00.000'", parameters.get("START_TIME"));
        assertEquals("'2027-Jan-02 00:00:00.000'", parameters.get("STOP_TIME"));
        assertEquals("'1 h'", parameters.get("STEP_SIZE"));
        assertFalse(parameters.containsKey("TLIST"));
    }

    @Test
    void mapsExplicitEpochsWithoutRangeParameters() {
        var parameters = mapper.toQueryParameters(new HorizonsVectorRequest(
                "499",
                "500@0",
                new HorizonsEpochSelection.Explicit(List.of(start, stop))));

        assertEquals(ALLOWED_EXPLICIT_PARAMETERS, parameters.keySet());
        assertEquals(
                "'2027-Jan-01 00:00:00.000','2027-Jan-02 00:00:00.000'",
                parameters.get("TLIST"));
        assertEquals("CAL", parameters.get("TLIST_TYPE"));
        assertFalse(parameters.containsKey("START_TIME"));
        assertFalse(parameters.containsKey("STOP_TIME"));
        assertFalse(parameters.containsKey("STEP_SIZE"));
    }

    @Test
    void rejectsRangeStepsHorizonsCannotRepresent() {
        var request = new HorizonsVectorRequest(
                "499",
                "500@0",
                new HorizonsEpochSelection.Range(start, stop, Duration.ofSeconds(30)));

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.toQueryParameters(request));
    }
}
