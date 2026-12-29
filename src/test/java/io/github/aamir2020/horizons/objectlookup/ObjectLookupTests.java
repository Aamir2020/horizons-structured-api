package io.github.aamir2020.horizons.objectlookup;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult.HttpFailure;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult.Success;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ObjectLookupTests {
    private static final String PATH = "/api/v1/objects/search";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HorizonsClient client;

    @Test
    void preservesEveryMatchAndCachesTheTrimmedQuery() throws Exception {
        String body = new ClassPathResource("fixtures/horizons/lookup-juno.json")
                .getContentAsString(StandardCharsets.UTF_8);
        when(client.lookup("Juno")).thenReturn(new Success(body));
        for (String query : List.of(" Juno ", "Juno")) {
            mvc.perform(get(PATH).param("query", query))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(3))
                    .andExpect(jsonPath("$.matches.length()").value(3))
                    .andExpect(jsonPath("$.matches[0].id").value("-61"))
                    .andExpect(jsonPath("$.matches[1].classification").value("spacecraft"))
                    .andExpect(jsonPath("$.matches[2].name").value("3 Juno"))
                    .andExpect(jsonPath("$.matches[2].designation").value("A804 RA"))
                    .andExpect(jsonPath("$.matches[2].aliases[1]").value("I04R00A"));
        }
        verify(client).lookup("Juno");
    }

    @Test
    void supportsZeroAndOneMatch() throws Exception {
        when(client.lookup("unknown")).thenReturn(new Success("{\"count\":\"0\"}"));
        when(client.lookup("499")).thenReturn(new Success("""
                {"count":1,"result":[{"name":"Mars","spkid":"499","pdes":null,"alias":[],"type":"planet"}]}
                """));
        mvc.perform(get(PATH).param("query", "unknown"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.matches").isEmpty());
        mvc.perform(get(PATH).param("query", "499"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.matches[0].id").value("499"));
    }

    @Test
    void rejectsInvalidQueriesLocally() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isBadRequest());
        for (String query : List.of("  ", "x".repeat(129))) {
            mvc.perform(get(PATH).param("query", query)).andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        verifyNoInteractions(client);
    }

    @Test
    void normalizesFailuresWithoutCachingThem() throws Exception {
        when(client.lookup("bad")).thenReturn(new HttpFailure(400, "invalid"),
                new Success("{\"count\":1,\"result\":[]}"), new Success("invalid json"),
                new Success("{\"error\":\"invalid\"}"));
        for (int code : List.of(422, 502, 502, 422)) {
            mvc.perform(get(PATH).param("query", "bad")).andExpect(status().is(code))
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(code));
        }
    }
}
