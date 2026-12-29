package io.github.aamir2020.horizons.objectlookup;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ObjectLookupController {
    private final ObjectLookupService service;

    public ObjectLookupController(ObjectLookupService service) {
        this.service = service;
    }

    @GetMapping(value = "/api/v1/objects/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Find Horizons objects by name, identifier or designation",
            description = "Returns all matches in Horizons order. An empty list means no objects matched.")
    @ApiResponse(responseCode = "200", description = "All matching objects.", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Missing or invalid query.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Search rejected by Horizons.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Queue is busy.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "502", description = "Unexpected lookup response.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Horizons unavailable.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "504", description = "Horizons timed out.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ObjectSearchResponse search(
            @Parameter(example = "Juno") @RequestParam @NotBlank @Size(max = 128) String query) {
        return service.search(query);
    }
}
