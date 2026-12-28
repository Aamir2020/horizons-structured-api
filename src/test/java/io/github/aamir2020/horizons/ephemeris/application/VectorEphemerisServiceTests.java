package io.github.aamir2020.horizons.ephemeris.application;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.aamir2020.horizons.ephemeris.api.CenterSelector;
import io.github.aamir2020.horizons.ephemeris.api.TargetSelector;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisRequest;
import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult;
import io.github.aamir2020.horizons.horizons.HorizonsErrorDetector;
import io.github.aamir2020.horizons.horizons.HorizonsGateway;
import io.github.aamir2020.horizons.horizons.HorizonsQueryMapper;
import io.github.aamir2020.horizons.horizons.HorizonsVectorParser;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class VectorEphemerisServiceTests {
    private final HorizonsClient client = mock(HorizonsClient.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final VectorEphemerisService service = new VectorEphemerisService(client,
            new HorizonsVectorParser(new ObjectMapper(), new HorizonsErrorDetector()),
            new VectorRequestCoordinator(new HorizonsQueryMapper(), registry), new HorizonsGateway(registry), registry);

    @Test
    void serializesDistinctQueriesAndSharesIdenticalWork() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var success = fixture();
        when(client.fetchVectors(any())).thenAnswer(invocation -> {
            entered.countDown();
            assertTrue(release.await(8, TimeUnit.SECONDS));
            return success;
        });

        try (var pool = Executors.newFixedThreadPool(3)) {
            var first = pool.submit(() -> service.fetch(request(0)));
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            var duplicate = pool.submit(() -> service.fetch(request(0)));
            var distinct = pool.submit(() -> service.fetch(request(1)));
            try {
                await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
                    assertEquals(1, registry.get("horizons.cache.coalesced").counter().count());
                    assertEquals(1, registry.get("horizons.queue.depth").gauge().value());
                });
                verify(client).fetchVectors(any());
            } finally {
                release.countDown();
            }
            assertSame(first.get(), duplicate.get());
            assertSame(first.get(), service.fetch(request(0)));
            distinct.get();
            verify(client, times(2)).fetchVectors(any());
            assertEquals(1, registry.get("horizons.cache.hits").counter().count());
        }
    }

    @Test
    void rejectsOverflowWithoutCallingHorizons() throws Exception {
        var release = new CountDownLatch(1);
        var success = fixture();
        when(client.fetchVectors(any())).thenAnswer(invocation -> {
            assertTrue(release.await(8, TimeUnit.SECONDS));
            return success;
        });
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                for (int i = 0; i < 17; i++) {
                    var query = request(i);
                    pool.submit(() -> service.fetch(query));
                }
                await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                        assertEquals(16, registry.get("horizons.queue.depth").gauge().value()));
                var error = assertThrows(ResponseStatusException.class, () -> service.fetch(request(17)));
                assertEquals(429, error.getStatusCode().value());
                assertEquals(1, registry.get("horizons.queue.rejected").counter().count());
                verify(client).fetchVectors(any());
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void retriesOnlyTransientFailuresAndCachesOnlyParsedSuccesses() throws IOException {
        when(client.fetchVectors(any()))
                .thenReturn(new HorizonsClientResult.HttpFailure(400, "invalid"))
                .thenReturn(new HorizonsClientResult.Success("invalid json"))
                .thenReturn(new HorizonsClientResult.Success("{\"error\":\"No matches found\"}"))
                .thenReturn(new HorizonsClientResult.HttpFailure(503, "unavailable"))
                .thenReturn(fixture());

        for (int code : List.of(422, 502, 404)) {
            var error = assertThrows(ResponseStatusException.class, () -> service.fetch(request(0)));
            assertEquals(code, error.getStatusCode().value());
        }
        assertSame(service.fetch(request(0)), service.fetch(request(0)));
        verify(client, times(5)).fetchVectors(any());
        assertEquals(5, registry.get("horizons.upstream.latency").timer().count());
        assertEquals(1, registry.get("horizons.upstream.retries").counter().count());
        assertEquals(1, registry.get("horizons.parser.failures").counter().count());
    }

    private VectorEphemerisRequest request(int offset) {
        return new VectorEphemerisRequest(new TargetSelector("499"), new CenterSelector("500@0"),
                null, List.of(Instant.parse("2027-01-01T00:00:00Z").plusSeconds(offset)));
    }

    private HorizonsClientResult.Success fixture() throws IOException {
        return new HorizonsClientResult.Success(new ClassPathResource("fixtures/horizons/vector-success.json")
                .getContentAsString(StandardCharsets.UTF_8));
    }
}
