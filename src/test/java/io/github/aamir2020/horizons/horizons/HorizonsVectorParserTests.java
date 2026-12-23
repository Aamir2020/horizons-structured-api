package io.github.aamir2020.horizons.horizons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.aamir2020.horizons.ephemeris.domain.DistanceUnit;
import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.TimeScale;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VelocityUnit;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class HorizonsVectorParserTests {
    private final HorizonsVectorParser parser =
            new HorizonsVectorParser(new ObjectMapper(), new HorizonsErrorDetector());

    @Test
    void parsesAPlanetVectorWithScientificNotationAndNegativeValues() throws IOException {
        var response = parser.parse(fixture("vector-success.json"));

        assertEquals("499", response.target().id());
        assertEquals("Mars", response.target().name());
        assertEquals("0", response.center().id());
        assertEquals("Solar System Barycenter", response.center().name());
        assertEquals(ReferenceFrame.ICRF, response.referenceFrame());
        assertEquals(ReferencePlane.FRAME, response.referencePlane());
        assertEquals(TimeScale.UTC, response.timeScale());
        assertEquals(VectorCorrection.NONE, response.correction());
        assertEquals(DistanceUnit.KILOMETER, response.units().position());
        assertEquals(VelocityUnit.KILOMETERS_PER_SECOND, response.units().velocity());
        assertEquals("NASA/JPL Horizons API", response.source().system());
        assertEquals("1.2", response.source().apiVersion());
        assertEquals(1, response.states().size());

        var state = response.states().getFirst();
        assertEquals("A.D. 2027-Jan-01 00:00:00.0000", state.epoch());
        assertEquals(new BigDecimal("2461406.500000000"), state.julianDate());
        assertEquals(new BigDecimal("-1.533514964395045E+08"), state.position().x());
        assertEquals(new BigDecimal("-1.804074104053890E+01"), state.velocity().x());
        assertEquals(new BigDecimal("2.458370796667219E+08"), state.range());
        assertEquals(new BigDecimal("1.097967541450412E+00"), state.rangeRate());
    }

    @Test
    void mapsUnavailableOptionalFieldsWithoutDependingOnColumnSpacing() throws IOException {
        var response = parser.parse(fixture("vector-unavailable-fields.json"));

        assertEquals("599", response.target().id());
        assertEquals(ReferenceFrame.ICRF, response.referenceFrame());
        assertEquals(ReferencePlane.ECLIPTIC, response.referencePlane());
        assertEquals(TimeScale.TDB, response.timeScale());
        assertEquals(DistanceUnit.KILOMETER, response.units().position());
        assertEquals(VelocityUnit.KILOMETERS_PER_DAY, response.units().velocity());

        var state = response.states().getFirst();
        assertTrue(state.position().x().signum() < 0);
        assertNull(state.range());
        assertNull(state.rangeRate());
    }

    @Test
    void detectsAnUpstreamErrorInsideAnHttp200JsonPayload() throws IOException {
        var exception = assertThrows(
                HorizonsUpstreamErrorException.class,
                () -> parser.parse(fixture("vector-error.json")));

        assertTrue(exception.getMessage().contains("no TLIST values found"));
    }

    @Test
    void reportsUnexpectedFormatsWithATypedFormatException() {
        var exception = assertThrows(
                HorizonsFormatException.class,
                () -> parser.parse("""
                        {
                          "signature": {"source": "NASA/JPL Horizons API", "version": "1.2"},
                          "result": "Target body name: Mars (499)\\n$$SOE\\ninvalid"
                        }
                        """));

        assertInstanceOf(HorizonsFormatException.class, exception);
        assertTrue(exception.getMessage().contains("$$EOE"));
    }

    private String fixture(String name) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/horizons/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing fixture: " + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
