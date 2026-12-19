package io.github.aamir2020.horizons.horizons

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class HorizonsQueryMapperTests {
    private val mapper = HorizonsQueryMapper()
    private val start = Instant.parse("2027-01-01T00:00:00Z")
    private val stop = Instant.parse("2027-01-02T00:00:00Z")

    @Test
    fun `maps a range request to allow-listed vector parameters`() {
        val parameters =
            mapper.toQueryParameters(
                HorizonsVectorRequest(
                    target = "499",
                    center = "500@0",
                    epochs = HorizonsEpochSelection.Range(start, stop, Duration.ofHours(1)),
                    referenceFrame = ReferenceFrame.B1950,
                    referencePlane = ReferencePlane.BODY_EQUATOR,
                    units = VectorUnits.AU_D,
                    correction = VectorCorrection.LT_PLUS_S,
                ),
            )

        assertEquals(ALLOWED_RANGE_PARAMETERS, parameters.keys)
        assertEquals("VECTORS", parameters["EPHEM_TYPE"])
        assertEquals("YES", parameters["CSV_FORMAT"])
        assertEquals("3", parameters["VEC_TABLE"])
        assertEquals("B1950", parameters["REF_SYSTEM"])
        assertEquals("BODY EQUATOR", parameters["REF_PLANE"])
        assertEquals("AU-D", parameters["OUT_UNITS"])
        assertEquals("LT+S", parameters["VEC_CORR"])
        assertEquals("'2027-Jan-01 00:00:00.000'", parameters["START_TIME"])
        assertEquals("'2027-Jan-02 00:00:00.000'", parameters["STOP_TIME"])
        assertEquals("'1 h'", parameters["STEP_SIZE"])
        assertFalse(parameters.containsKey("TLIST"))
    }

    @Test
    fun `maps explicit epochs without range parameters`() {
        val parameters =
            mapper.toQueryParameters(
                HorizonsVectorRequest(
                    target = "499",
                    center = "500@0",
                    epochs = HorizonsEpochSelection.Explicit(listOf(start, stop)),
                ),
            )

        assertEquals(ALLOWED_EXPLICIT_PARAMETERS, parameters.keys)
        assertEquals(
            "'2027-Jan-01 00:00:00.000','2027-Jan-02 00:00:00.000'",
            parameters["TLIST"],
        )
        assertEquals("CAL", parameters["TLIST_TYPE"])
        assertFalse(parameters.containsKey("START_TIME"))
        assertFalse(parameters.containsKey("STOP_TIME"))
        assertFalse(parameters.containsKey("STEP_SIZE"))
    }

    @Test
    fun `rejects range steps Horizons cannot represent`() {
        val request =
            HorizonsVectorRequest(
                target = "499",
                center = "500@0",
                epochs = HorizonsEpochSelection.Range(start, stop, Duration.ofSeconds(30)),
            )

        assertFailsWith<IllegalArgumentException> {
            mapper.toQueryParameters(request)
        }
    }

    private companion object {
        val COMMON_PARAMETERS =
            setOf(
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
            )
        val ALLOWED_RANGE_PARAMETERS = COMMON_PARAMETERS + setOf("START_TIME", "STOP_TIME", "STEP_SIZE")
        val ALLOWED_EXPLICIT_PARAMETERS = COMMON_PARAMETERS + setOf("TLIST", "TLIST_TYPE")
    }
}
