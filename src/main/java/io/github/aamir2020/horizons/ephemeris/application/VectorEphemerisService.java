package io.github.aamir2020.horizons.ephemeris.application;

import io.github.aamir2020.horizons.ephemeris.api.BatchVectorRequest;
import io.github.aamir2020.horizons.ephemeris.api.BatchVectorResponse;
import io.github.aamir2020.horizons.ephemeris.api.EpochRange;
import io.github.aamir2020.horizons.ephemeris.api.TargetSelector;
import io.github.aamir2020.horizons.ephemeris.api.VectorOptions;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisRequest;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisResponse;
import io.github.aamir2020.horizons.horizons.HorizonsClient;
import io.github.aamir2020.horizons.horizons.HorizonsEpochSelection;
import io.github.aamir2020.horizons.horizons.HorizonsErrorDetector;
import io.github.aamir2020.horizons.horizons.HorizonsFormatException;
import io.github.aamir2020.horizons.horizons.HorizonsGateway;
import io.github.aamir2020.horizons.horizons.HorizonsUpstreamErrorException;
import io.github.aamir2020.horizons.horizons.HorizonsVectorParser;
import io.github.aamir2020.horizons.horizons.HorizonsVectorRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.ArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VectorEphemerisService {
    private final HorizonsClient client;
    private final HorizonsVectorParser parser;

    private final VectorRequestCoordinator coordinator;
    private final HorizonsGateway gateway;
    private final Counter parserFailures;

    public VectorEphemerisService(HorizonsClient client, HorizonsVectorParser parser,
            VectorRequestCoordinator coordinator, HorizonsGateway gateway, MeterRegistry registry) {
        this.client = client;
        this.parser = parser;
        this.coordinator = coordinator;
        this.gateway = gateway;
        parserFailures = registry.counter("horizons.parser.failures");
    }

    public VectorEphemerisResponse fetch(VectorEphemerisRequest request) {
        return fetch(request.getTarget(), request);
    }

    public BatchVectorResponse fetchBatch(BatchVectorRequest request) {
        var results = new ArrayList<BatchVectorResponse.Result>();
        for (TargetSelector target : request.getTargets()) {
            try {
                results.add(new BatchVectorResponse.Result(target, fetch(target, request), null));
            } catch (ResponseStatusException failure) {
                results.add(new BatchVectorResponse.Result(target, null, failure.getBody()));
            }
        }
        return new BatchVectorResponse(results);
    }

    private VectorEphemerisResponse fetch(TargetSelector target, VectorOptions request) {
        EpochRange range = request.getEpochRange();
        HorizonsEpochSelection epochs = range == null
                ? new HorizonsEpochSelection.Explicit(request.getEpochs())
                : new HorizonsEpochSelection.Range(range.start(), range.stop(), range.step());
        var query = new HorizonsVectorRequest(
                target.id(), request.getCenter().id(), epochs,
                request.getReferenceFrame(), request.getReferencePlane(),
                request.getUnits(), request.getCorrection());

        return coordinator.fetch(query, () -> parse(gateway.execute(() -> client.fetchVectors(query))));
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
}
