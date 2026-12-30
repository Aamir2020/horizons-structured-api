package io.github.aamir2020.horizons.ephemeris.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import io.github.aamir2020.horizons.ephemeris.application.VectorEphemerisService;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ephemerides/vectors")
@Tag(name = "Vector ephemerides", description = "Structured Cartesian state vectors from JPL Horizons.")
public class VectorEphemerisController {
    private static final String REQUEST_EXAMPLE = """
            {
              "target": { "id": "499" },
              "center": { "id": "500@0" },
              "epochRange": {
                "start": "2027-01-01T00:00:00Z",
                "stop": "2027-01-02T00:00:00Z",
                "step": "PT1H"
              },
              "referenceFrame": "ICRF",
              "referencePlane": "FRAME",
              "units": "KM_S",
              "correction": "NONE"
            }
            """;

    private static final String RESPONSE_EXAMPLE = """
            {
              "target": { "id": "499", "name": "Mars" },
              "center": { "id": "0", "name": "Solar System Barycenter" },
              "referenceFrame": "ICRF",
              "referencePlane": "FRAME",
              "timeScale": "UTC",
              "correction": "NONE",
              "units": {
                "position": "KILOMETER",
                "velocity": "KILOMETERS_PER_SECOND",
                "range": "KILOMETER",
                "rangeRate": "KILOMETERS_PER_SECOND"
              },
              "states": [
                {
                  "epoch": "2027-01-01T00:00:00.000",
                  "julianDate": 2461406.5,
                  "position": { "x": -1.2e8, "y": 1.8e8, "z": 6.7e6 },
                  "velocity": { "x": -18.2, "y": -10.4, "z": 0.2 },
                  "range": 2.2e8,
                  "rangeRate": -3.4
                }
              ],
              "source": { "system": "JPL Horizons", "apiVersion": "1.3" },
              "warnings": []
            }
            """;

    private final VectorEphemerisService service;

    public VectorEphemerisController(VectorEphemerisService service) {
        this.service = service;
    }

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Generate a vector ephemeris",
            description = "Accepts either a uniform UTC range or an explicit list of UTC instants.",
            requestBody = @RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = VectorEphemerisRequest.class),
                            examples = @ExampleObject(
                                    name = "Mars from the solar-system barycenter",
                                    value = REQUEST_EXAMPLE))))
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Structured vector ephemeris.",
                content = @Content(
                        schema = @Schema(implementation = VectorEphemerisResponse.class),
                        examples = @ExampleObject(name = "Mars vector", value = RESPONSE_EXAMPLE))),
        @ApiResponse(responseCode = "400", description = "Malformed or invalid request.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "No matching object.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "409", description = "Multiple objects matched.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "422", description = "Horizons rejected the query.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Horizons request queue is busy.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Unexpected Horizons response.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "503", description = "Horizons unavailable.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "504", description = "Horizons timed out.",
                content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ProblemDetail.class)))
    })
    public VectorEphemerisResponse createVectorEphemeris(
            @Valid @org.springframework.web.bind.annotation.RequestBody VectorEphemerisRequest request) {
        return service.fetch(request);
    }

    @PostMapping(value = "/batch", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Generate vectors for up to ten targets with shared epochs and options",
            description = "Processes targets sequentially in request order. Individual failures appear in results.")
    @ApiResponse(responseCode = "200", description = "One response or error per requested target.",
            content = @Content(schema = @Schema(implementation = BatchVectorResponse.class)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid batch.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public BatchVectorResponse createBatch(
            @Valid @org.springframework.web.bind.annotation.RequestBody BatchVectorRequest request) {
        return service.fetchBatch(request);
    }
}
