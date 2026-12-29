package io.github.aamir2020.horizons.horizons;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.net.URI;
import java.util.function.Function;
import org.springframework.web.util.UriBuilder;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class HorizonsClient {
    private final RestClient restClient;
    private final HorizonsQueryMapper queryMapper;

    public HorizonsClient(RestClient restClient, HorizonsQueryMapper queryMapper) {
        this.restClient = restClient;
        this.queryMapper = queryMapper;
    }

    public HorizonsClientResult fetchVectors(HorizonsVectorRequest request) {
        Map<String, String> queryParameters = queryMapper.toQueryParameters(request);

        return get(builder -> {
            queryParameters.forEach(builder::queryParam);
            return builder.build();
        });
    }

    public HorizonsClientResult lookup(String query) {
        return get(builder -> builder.replacePath("/api/horizons_lookup.api")
                .queryParam("format", "json")
                .queryParam("sstr", "{query}")
                .build(query));
    }

    private HorizonsClientResult get(Function<UriBuilder, URI> uri) {
        try {
            return restClient.get().uri(uri)
                    .exchange((clientRequest, response) -> {
                        String body = new String(
                                response.getBody().readAllBytes(),
                                StandardCharsets.UTF_8);

                        if (response.getStatusCode().is2xxSuccessful()) {
                            return new HorizonsClientResult.Success(body);
                        }
                        return new HorizonsClientResult.HttpFailure(
                                response.getStatusCode().value(),
                                body);
                    });
        } catch (RestClientException exception) {
            String message = exception.getMessage() == null
                    ? "Horizons request failed"
                    : exception.getMessage();
            return new HorizonsClientResult.TransportFailure(message, exception);
        }
    }
}
