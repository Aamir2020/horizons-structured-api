package io.github.aamir2020.horizons.ephemeris.api;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult.Success;
import io.github.aamir2020.horizons.horizons.HorizonsEpochSelection;
import io.github.aamir2020.horizons.horizons.HorizonsVectorRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.application.name=batch-vector-test")
@AutoConfigureMockMvc
class BatchVectorIntegrationTests {
    private static final String VECTORS = "/api/v1/ephemerides/vectors";
    private static final String BATCH = VECTORS + "/batch";
    private static final String BODY = """
            {"targets":[%s],"center":{"id":"500@0"},"epochs":["%s"]}
            """;
    private static final String MARS = "{\"id\":\"499\"}";
    private static final String JUPITER = "{\"id\":\"599\"}";
    private static final String START = "2027-01-01T00:00:00Z";

    @MockitoBean
    private HorizonsClient client;

    @Autowired
    private MockMvc mvc;

    @Test
    void reusesSingleTargetCacheAndPreservesDuplicateResults() throws Exception {
        var mars = query("499", START);
        var jupiter = query("599", START);
        when(client.fetchVectors(mars)).thenReturn(fixture("vector-success"));
        when(client.fetchVectors(jupiter)).thenReturn(fixture("vector-unavailable-fields"));

        mvc.perform(post(VECTORS).contentType(MediaType.APPLICATION_JSON).content("""
                {"target":{"id":"499"},"center":{"id":"500@0"},"epochs":["2027-01-01T00:00:00Z"]}
                """)).andExpect(status().isOk());

        mvc.perform(post(BATCH).contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted(String.join(",", MARS, JUPITER, JUPITER), START)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(3))
                .andExpect(jsonPath("$.results[0].response.target.name").value("Mars"))
                .andExpect(jsonPath("$.results[1].response.target.name").value("Jupiter"))
                .andExpect(jsonPath("$.results[2].response.target.id").value("599"))
                .andExpect(jsonPath("$.results[2].error").doesNotExist());

        var order = inOrder(client);
        order.verify(client).fetchVectors(mars);
        order.verify(client).fetchVectors(jupiter);
        verifyNoMoreInteractions(client);
    }

    @Test
    void continuesAfterAnIndividualFailureInRequestOrder() throws Exception {
        String epoch = "2027-01-02T00:00:00Z";
        var missing = query("unknown", epoch);
        var mars = query("499", epoch);
        when(client.fetchVectors(missing)).thenReturn(new Success("{\"error\":\"No matches found\"}"));
        when(client.fetchVectors(mars)).thenReturn(fixture("vector-success"));

        mvc.perform(post(BATCH).contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("{\"id\":\"unknown\"}," + MARS, epoch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].target.id").value("unknown"))
                .andExpect(jsonPath("$.results[0].error.status").value(404))
                .andExpect(jsonPath("$.results[0].response").doesNotExist())
                .andExpect(jsonPath("$.results[1].response.target.id").value("499"));
        var order = inOrder(client);
        order.verify(client).fetchVectors(missing);
        order.verify(client).fetchVectors(mars);
    }

    @Test
    void validatesWholeBatchBeforeDispatch() throws Exception {
        String oversized = String.join(",", Collections.nCopies(11, MARS));
        for (String targets : List.of("", oversized, MARS + ",null", MARS + ",{\"id\":\" \"}")) {
            mvc.perform(post(BATCH).contentType(MediaType.APPLICATION_JSON)
                            .content(BODY.formatted(targets, START)))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        mvc.perform(post(BATCH).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targets\":[{\"id\":\"499\"}],\"center\":{\"id\":\"500@0\"}}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void documentsBatchLimit() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['" + BATCH + "'].post").exists())
                .andExpect(jsonPath("$.components.schemas.BatchVectorRequest.properties.targets.maxItems").value(10));
    }

    private HorizonsVectorRequest query(String id, String instant) {
        return new HorizonsVectorRequest(id, "500@0",
                new HorizonsEpochSelection.Explicit(List.of(Instant.parse(instant))));
    }

    private Success fixture(String name) throws Exception {
        return new Success(new ClassPathResource("fixtures/horizons/" + name + ".json")
                .getContentAsString(StandardCharsets.UTF_8));
    }
}
