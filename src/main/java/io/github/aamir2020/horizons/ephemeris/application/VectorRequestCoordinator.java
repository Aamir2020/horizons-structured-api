package io.github.aamir2020.horizons.ephemeris.application;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisResponse;
import io.github.aamir2020.horizons.horizons.HorizonsQueryMapper;
import io.github.aamir2020.horizons.horizons.HorizonsVectorRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public final class VectorRequestCoordinator {
    private static final int MAX_WAITING = 16;
    private final Semaphore upstream = new Semaphore(1, true);
    private final Map<Map<String, String>, CompletableFuture<VectorEphemerisResponse>> pending = new HashMap<>();
    private final Cache<Map<String, String>, VectorEphemerisResponse> cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(10))
            .maximumWeight(50_000)
            .weigher((Map<String, String> key, VectorEphemerisResponse response) -> response.states().size())
            .build();
    private final HorizonsQueryMapper mapper;
    private final Counter hits;
    private final Counter misses;
    private final Counter coalesced;
    private final Counter rejected;

    public VectorRequestCoordinator(HorizonsQueryMapper mapper, MeterRegistry registry) {
        this.mapper = mapper;
        hits = registry.counter("horizons.cache.hits");
        misses = registry.counter("horizons.cache.misses");
        coalesced = registry.counter("horizons.cache.coalesced");
        rejected = registry.counter("horizons.queue.rejected");
        registry.gauge("horizons.queue.depth", upstream, Semaphore::getQueueLength);
    }

    VectorEphemerisResponse fetch(HorizonsVectorRequest query, Supplier<VectorEphemerisResponse> load) {
        var key = mapper.toQueryParameters(query);
        var candidate = new CompletableFuture<VectorEphemerisResponse>();
        CompletableFuture<VectorEphemerisResponse> existing;
        // Keep admission atomic, but never hold this lock during I/O or a wait.
        synchronized (pending) {
            var cached = cache.getIfPresent(key);
            if (cached != null) {
                hits.increment();
                return cached;
            }
            existing = pending.get(key);
            if (existing == null) {
                if (pending.size() >= MAX_WAITING + 1) {
                    throw busy();
                }
                pending.put(key, candidate);
                misses.increment();
            }
        }

        if (existing != null) {
            coalesced.increment();
            return await(existing);
        }
        try {
            var response = serialized(load);
            cache.put(key, response);
            candidate.complete(response);
            return response;
        } catch (RuntimeException | Error failure) {
            candidate.completeExceptionally(failure);
            throw failure;
        } finally {
            synchronized (pending) {
                pending.remove(key);
            }
        }
    }

    private VectorEphemerisResponse serialized(Supplier<VectorEphemerisResponse> load) {
        try {
            if (!upstream.tryAcquire(10, TimeUnit.SECONDS)) {
                throw busy();
            }
        } catch (InterruptedException ex) {
            throw interrupted(ex);
        }
        try {
            return load.get();
        } finally {
            upstream.release();
        }
    }

    private VectorEphemerisResponse await(CompletableFuture<VectorEphemerisResponse> result) {
        try {
            return result.get(120, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Shared Horizons request timed out.", ex);
        } catch (InterruptedException ex) {
            throw interrupted(ex);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof RuntimeException failure) {
                throw failure;
            }
            throw new IllegalStateException(ex.getCause());
        }
    }

    private ResponseStatusException busy() {
        rejected.increment();
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Horizons request queue is busy.");
    }

    private ResponseStatusException interrupted(InterruptedException ex) {
        Thread.currentThread().interrupt();
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Horizons request interrupted.", ex);
    }
}
