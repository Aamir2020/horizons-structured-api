package io.github.aamir2020.horizons.ephemeris.api

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
class VectorEphemerisContractIntegrationTests(
    @Autowired private val mockMvc: MockMvc,
) {
    @Test
    fun `publishes the vector endpoint in OpenAPI`() {
        mockMvc
            .get("/v3/api-docs")
            .andExpect {
                status { isOk() }
                jsonPath("$['paths']['/api/v1/ephemerides/vectors']['post']") { exists() }
                jsonPath("$['components']['schemas']['VectorEphemerisRequest']") { exists() }
                jsonPath("$['components']['schemas']['VectorEphemerisResponse']") { exists() }
            }
    }

    @Test
    fun `accepts a valid contract but reports the integration as not implemented`() {
        mockMvc
            .post("/api/v1/ephemerides/vectors") {
                contentType = MediaType.APPLICATION_JSON
                content = VALID_REQUEST
            }.andExpect {
                status { isNotImplemented() }
            }
    }

    @Test
    fun `rejects a request containing both range and explicit epochs`() {
        mockMvc
            .post("/api/v1/ephemerides/vectors") {
                contentType = MediaType.APPLICATION_JSON
                content = REQUEST_WITH_BOTH_TIME_SELECTIONS
            }.andExpect {
                status { isBadRequest() }
            }
    }
}

private const val VALID_REQUEST =
    """
    {
      "target": { "id": "499" },
      "center": { "id": "500@0" },
      "epochRange": {
        "start": "2027-01-01T00:00:00Z",
        "stop": "2027-01-02T00:00:00Z",
        "step": "PT1H"
      }
    }
    """

private const val REQUEST_WITH_BOTH_TIME_SELECTIONS =
    """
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
    """
