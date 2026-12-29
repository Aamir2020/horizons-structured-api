package io.github.aamir2020.horizons.objectlookup;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsGateway;
import io.github.aamir2020.horizons.objectlookup.ObjectSearchResponse.Match;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class ObjectLookupService {
    private final HorizonsClient client;
    private final HorizonsGateway gateway;
    private final ObjectMapper mapper;
    private final Counter parserFailures;
    private final Cache<String, ObjectSearchResponse> cache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    public ObjectLookupService(HorizonsClient client, HorizonsGateway gateway,
            ObjectMapper mapper, MeterRegistry registry) {
        this.client = client;
        this.gateway = gateway;
        this.mapper = mapper;
        parserFailures = registry.counter("horizons.parser.failures");
    }

    public ObjectSearchResponse search(String query) {
        return cache.get(query.strip(), key -> parse(gateway.execute(() -> client.lookup(key))));
    }

    private ObjectSearchResponse parse(String body) {
        try {
            LookupPayload payload = mapper.readValue(body, LookupPayload.class);
            if (payload == null) {
                throw new IllegalArgumentException("Missing lookup payload");
            }
            if (payload.error() != null && !payload.error().isBlank()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Horizons rejected the search.");
            }
            int count = Integer.parseInt(payload.count());
            List<Entry> entries = payload.result() == null ? List.of() : payload.result();
            if (entries.size() != count) {
                throw new IllegalArgumentException("Lookup result count mismatch");
            }
            return new ObjectSearchResponse(count, entries.stream().map(this::match).toList());
        } catch (JacksonException | IllegalArgumentException ex) {
            parserFailures.increment();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected Horizons lookup response.", ex);
        }
    }

    private Match match(Entry entry) {
        if (entry == null || missing(entry.spkid()) || missing(entry.name()) || missing(entry.type())
                || entry.alias() == null || entry.alias().stream().anyMatch(this::missing)) {
            throw new IllegalArgumentException("Incomplete lookup match");
        }
        return new Match(entry.spkid(), entry.name(), entry.type(), entry.pdes(), List.copyOf(entry.alias()));
    }

    private boolean missing(String value) {
        return value == null || value.isBlank();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record LookupPayload(String count, List<Entry> result, String error) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Entry(String spkid, String name, String type, String pdes, List<String> alias) {
    }
}
