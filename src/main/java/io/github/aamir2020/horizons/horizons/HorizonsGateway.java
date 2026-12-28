package io.github.aamir2020.horizons.horizons;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public final class HorizonsGateway {
    private static final int MAX_WAITING = 16;
    private final Semaphore admission = new Semaphore(MAX_WAITING + 1);
    private final Semaphore upstream = new Semaphore(1, true);
    private final Timer latency;
    private final Counter retries;
    private final Counter rejected;

    public HorizonsGateway(MeterRegistry registry) {
        latency = registry.timer("horizons.upstream.latency");
        retries = registry.counter("horizons.upstream.retries");
        rejected = registry.counter("horizons.queue.rejected");
        registry.gauge("horizons.queue.depth", upstream, Semaphore::getQueueLength);
    }

    public String execute(Supplier<HorizonsClientResult> request) {
        if (!admission.tryAcquire()) {
            throw busy();
        }
        try {
            if (!upstream.tryAcquire(10, TimeUnit.SECONDS)) {
                throw busy();
            }
            try {
                return load(request);
            } finally {
                upstream.release();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Horizons request interrupted.", ex);
        } finally {
            admission.release();
        }
    }

    private String load(Supplier<HorizonsClientResult> request) throws InterruptedException {
        HorizonsClientResult result = latency.record(request);
        for (int attempt = 0; attempt < 2 && transientFailure(result); attempt++) {
            long delay = 250L << attempt;
            Thread.sleep(delay + ThreadLocalRandom.current().nextLong(delay));
            retries.increment();
            result = latency.record(request);
        }
        return switch (result) {
            case HorizonsClientResult.Success success -> success.body();
            case HorizonsClientResult.HttpFailure failure -> throw httpFailure(failure.statusCode());
            case HorizonsClientResult.TransportFailure failure -> throw transportFailure(failure.cause());
        };
    }

    private boolean transientFailure(HorizonsClientResult result) {
        if (result instanceof HorizonsClientResult.HttpFailure failure) {
            return switch (failure.statusCode()) {
                case 408, 429, 500, 502, 503, 504 -> true;
                default -> false;
            };
        }
        if (result instanceof HorizonsClientResult.TransportFailure failure) {
            for (Throwable cause = failure.cause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof ConnectException || cause instanceof SocketTimeoutException
                        || cause instanceof HttpTimeoutException) {
                    return true;
                }
            }
        }
        return false;
    }

    private ResponseStatusException busy() {
        rejected.increment();
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Horizons request queue is busy.");
    }

    private ResponseStatusException httpFailure(int status) {
        return switch (status) {
            case 408, 504 -> new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Horizons timed out.");
            case 400, 422 -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Horizons rejected the query.");
            case 429, 500, 502, 503 -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Horizons is temporarily unavailable.");
            default -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected Horizons HTTP response.");
        };
    }

    private ResponseStatusException transportFailure(Throwable cause) {
        for (Throwable current = cause; current != null; current = current.getCause()) {
            if (current instanceof HttpTimeoutException || current instanceof SocketTimeoutException) {
                return new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Horizons timed out.", cause);
            }
        }
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Horizons is unavailable.", cause);
    }
}
