package io.github.aamir2020.horizons.ephemeris.application;

import io.github.aamir2020.horizons.ephemeris.api.EpochRange;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisRequest;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisResponse;
import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsClientResult;
import io.github.aamir2020.horizons.horizons.HorizonsEpochSelection;
import io.github.aamir2020.horizons.horizons.HorizonsErrorDetector;
import io.github.aamir2020.horizons.horizons.HorizonsFormatException;
import io.github.aamir2020.horizons.horizons.HorizonsUpstreamErrorException;
import io.github.aamir2020.horizons.horizons.HorizonsVectorParser;
import io.github.aamir2020.horizons.horizons.HorizonsVectorRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VectorEphemerisService {
    private final HorizonsClient client;
    private final HorizonsVectorParser parser;

    private final VectorRequestCoordinator coordinator;
    private final Timer latency;
    private final Counter parserFailures;
    private final Counter retries;

    public VectorEphemerisService(HorizonsClient client, HorizonsVectorParser parser,
            VectorRequestCoordinator coordinator, MeterRegistry registry) {
        this.client = client;
        this.parser = parser;
        this.coordinator = coordinator;
        latency = registry.timer("horizons.upstream.latency");
        parserFailures = registry.counter("horizons.parser.failures");
        retries = registry.counter("horizons.upstream.retries");
    }

    public VectorEphemerisResponse fetch(VectorEphemerisRequest request) {
        EpochRange range = request.getEpochRange();
        HorizonsEpochSelection epochs = range == null
                ? new HorizonsEpochSelection.Explicit(request.getEpochs())
                : new HorizonsEpochSelection.Range(range.start(), range.stop(), range.step());
        var query = new HorizonsVectorRequest(
                request.getTarget().id(), request.getCenter().id(), epochs,
                request.getReferenceFrame(), request.getReferencePlane(),
                request.getUnits(), request.getCorrection());

        return coordinator.fetch(query, () -> load(query));
    }

    private VectorEphemerisResponse load(HorizonsVectorRequest query) {
        HorizonsClientResult result = latency.record(() -> client.fetchVectors(query));
        for (int attempt = 0; attempt < 2 && transientFailure(result); attempt++) {
            long delay = 250L << attempt;
            try {
                Thread.sleep(delay + ThreadLocalRandom.current().nextLong(delay));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Retry interrupted.", ex);
            }
            retries.increment();
            result = latency.record(() -> client.fetchVectors(query));
        }
        return switch (result) {
            case HorizonsClientResult.Success success -> parse(success.body());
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

    private VectorEphemerisResponse parse(String body) {
        try {
            return parser.parse(body);
        } catch (HorizonsFormatException ex) {
            parserFailures.increment();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected Horizons response.", ex);
        } catch (HorizonsUpstreamErrorException ex) {
            throw switch (HorizonsErrorDetector.classify(ex.getMessage())) {
                case NOT_FOUND -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No matching Horizons object.", ex);
                case AMBIGUOUS -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Specify a unique Horizons object ID.", ex);
                case INVALID_QUERY -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                        "Horizons rejected the query.", ex);
            };
        }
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
