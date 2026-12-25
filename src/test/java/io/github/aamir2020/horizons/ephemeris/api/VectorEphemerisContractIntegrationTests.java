package io.github.aamir2020.horizons.ephemeris.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VectorUnits;
import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult;
import io.github.aamir2020.horizons.horizons.HorizonsEpochSelection;
import io.github.aamir2020.horizons.horizons.HorizonsVectorRequest;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class VectorEphemerisContractIntegrationTests {
    private static final String VALID_REQUEST = """
            {
              "target": { "id": "499" },
              "center": { "id": "500@0" },
              "epochRange": {
                "start": "2027-01-01T00:00:00Z",
                "stop": "2027-01-02T00:00:00Z",
                "step": "PT1H"
              }
            }
            """;

    private static final String REQUEST_WITH_BOTH_TIME_SELECTIONS = """
            {
              "target": { "id": "499" },
              "center": { "id": "500@0" },
              "epochRange": {
                "start": "2027-01-01T00:00:00Z",
                "stop": "2027-01-02T00:00:00Z",
                "step": "PT1H"
              },
              "epochs": ["2027-01-01T00:00:00Z"]
            }
            """;

    private static final String REQUEST_WITH_NULL_DEFAULTED_OPTION = """
            {
              "target": { "id": "499" },
              "center": { "id": "500@0" },
              "epochs": ["2027-01-01T00:00:00Z"],
              "referenceFrame": null
            }
            """;

    @MockitoBean
    private HorizonsClient client;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishesTheVectorEndpointInOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['paths']['/api/v1/ephemerides/vectors']['post']").exists())
                .andExpect(jsonPath("$['paths']['/api/v1/ephemerides/vectors']['post']['responses']"
                        + "['502']['content']['application/problem+json']").exists())
                .andExpect(jsonPath("$['components']['schemas']['VectorEphemerisRequest']").exists())
                .andExpect(jsonPath("$['components']['schemas']['VectorEphemerisResponse']").exists())
                .andExpect(jsonPath("$['components']['schemas']['VectorEphemerisRequest']['required']")
                        .value(hasItems("target", "center")))
                .andExpect(jsonPath("$['components']['schemas']['VectorEphemerisResponse']['required']")
                        .value(hasItems(
                                "target",
                                "center",
                                "referenceFrame",
                                "referencePlane",
                                "timeScale",
                                "correction",
                                "units",
                                "states",
                                "source")))
                .andExpect(jsonPath(
                        "$['components']['schemas']['VectorEphemerisRequest']"
                                + "['properties']['referenceFrame']['default']")
                        .value("ICRF"));
    }

    @Test
    void preservesRequestDefaultsDuringJsonDeserialization() throws Exception {
        VectorEphemerisRequest request = objectMapper.readValue(VALID_REQUEST, VectorEphemerisRequest.class);

        assertEquals(ReferenceFrame.ICRF, request.getReferenceFrame());
        assertEquals(ReferencePlane.FRAME, request.getReferencePlane());
        assertEquals(VectorUnits.KM_S, request.getUnits());
        assertEquals(VectorCorrection.NONE, request.getCorrection());
        assertNull(request.getEpochs());
    }

    @Test
    void parsesTheRequestedExplicitEpoch() throws Exception {
        var query = new HorizonsVectorRequest("499", "500@0",
                new HorizonsEpochSelection.Explicit(List.of(Instant.parse("2027-01-01T00:00:00Z"))));
        String fixture = new ClassPathResource("fixtures/horizons/vector-success.json")
                .getContentAsString(StandardCharsets.UTF_8);
        when(client.fetchVectors(query)).thenReturn(new HorizonsClientResult.Success(fixture));

        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target":{"id":"499"},"center":{"id":"500@0"},
                                 "epochs":["2027-01-01T00:00:00Z"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target.name").value("Mars"))
                .andExpect(jsonPath("$.states[0].position.x").isNumber())
                .andExpect(jsonPath("$.states[0].velocity.z").isNumber())
                .andExpect(jsonPath("$.source.apiVersion").value("1.2"));
    }

    static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new HorizonsClientResult.Success("{\"error\":\"No matches found\"}"), 404),
                Arguments.of(new HorizonsClientResult.Success("{\"error\":\"Multiple matches found\"}"), 409),
                Arguments.of(new HorizonsClientResult.Success("{\"error\":\"Invalid time\"}"), 422),
                Arguments.of(new HorizonsClientResult.Success("{\"result\":\"Matching small-bodies:\"}"), 409),
                Arguments.of(new HorizonsClientResult.Success("{\"result\":\"No matches found\"}"), 404),
                Arguments.of(new HorizonsClientResult.Success("bad data"), 502),
                Arguments.of(new HorizonsClientResult.HttpFailure(503, "private"), 503),
                Arguments.of(new HorizonsClientResult.TransportFailure("private",
                        new RuntimeException(new HttpTimeoutException("timeout"))), 504));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void normalizesUpstreamErrors(HorizonsClientResult failure, int code) throws Exception {
        when(client.fetchVectors(any())).thenReturn(failure);
        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(code));
    }

    static Stream<String> invalidRequests() {
        return Stream.of("{", VALID_REQUEST.replace("PT1H", "PT30S"),
                VALID_REQUEST.replace("2027-01-02", "2026-01-02"),
                VALID_REQUEST.replace("2027-01-02", "2029-01-02"),
                VALID_REQUEST.replace("\"target\"", "\"units\":\"UNKNOWN\",\"target\""));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsMalformedOrUnsupportedRequests(String body) throws Exception {
        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsARequestContainingBothRangeAndExplicitEpochs() throws Exception {
        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_WITH_BOTH_TIME_SELECTIONS))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnExplicitNullForADefaultedOption() throws Exception {
        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_WITH_NULL_DEFAULTED_OPTION))
                .andExpect(status().isBadRequest());
    }
}
