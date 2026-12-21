package io.github.aamir2020.horizons.ephemeris.api;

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
import org.junit.jupiter.api.Test;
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

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishesTheVectorEndpointInOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['paths']['/api/v1/ephemerides/vectors']['post']").exists())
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
    void acceptsAValidContractButReportsTheIntegrationAsNotImplemented() throws Exception {
        mockMvc.perform(post("/api/v1/ephemerides/vectors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isNotImplemented());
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
