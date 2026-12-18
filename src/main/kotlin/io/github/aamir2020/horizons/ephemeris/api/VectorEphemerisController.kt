package io.github.aamir2020.horizons.ephemeris.api

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import io.swagger.v3.oas.annotations.parameters.RequestBody as OpenApiRequestBody

@RestController
@RequestMapping("/api/v1/ephemerides/vectors")
@Tag(name = "Vector ephemerides", description = "Structured Cartesian state vectors from JPL Horizons.")
class VectorEphemerisController {
    @PostMapping(consumes = [MediaType.APPLICATION_JSON_VALUE], produces = [MediaType.APPLICATION_JSON_VALUE])
    @Operation(
        summary = "Generate a vector ephemeris",
        description = "Accepts either a uniform UTC range or an explicit list of UTC instants.",
        requestBody =
            OpenApiRequestBody(
                required = true,
                content =
                    [
                        Content(
                            schema = Schema(implementation = VectorEphemerisRequest::class),
                            examples =
                                [
                                    ExampleObject(
                                        name = "Mars from the solar-system barycenter",
                                        value = REQUEST_EXAMPLE,
                                    ),
                                ],
                        ),
                    ],
            ),
    )
    @ApiResponses(
        value =
            [
                ApiResponse(
                    responseCode = "200",
                    description = "Structured vector ephemeris.",
                    content =
                        [
                            Content(
                                schema = Schema(implementation = VectorEphemerisResponse::class),
                                examples = [ExampleObject(name = "Mars vector", value = RESPONSE_EXAMPLE)],
                            ),
                        ],
                ),
                ApiResponse(
                    responseCode = "400",
                    description = "The request failed validation.",
                    content = [Content(schema = Schema(implementation = ProblemDetail::class))],
                ),
                ApiResponse(
                    responseCode = "501",
                    description = "Horizons integration is not implemented yet.",
                    content = [Content(schema = Schema(implementation = ProblemDetail::class))],
                ),
            ],
    )
    fun createVectorEphemeris(
        @Valid @RequestBody request: VectorEphemerisRequest,
    ): VectorEphemerisResponse =
        throw ResponseStatusException(
            HttpStatus.NOT_IMPLEMENTED,
            "Public Horizons vector integration will be implemented in issue #5",
        )
}

private const val REQUEST_EXAMPLE =
    """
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
    """

private const val RESPONSE_EXAMPLE =
    """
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
    """
