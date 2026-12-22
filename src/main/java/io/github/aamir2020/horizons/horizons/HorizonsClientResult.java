package io.github.aamir2020.horizons.horizons;

public sealed interface HorizonsClientResult {
    record Success(String body) implements HorizonsClientResult {
    }

    record HttpFailure(int statusCode, String body) implements HorizonsClientResult {
    }

    record TransportFailure(String message, Throwable cause) implements HorizonsClientResult {
    }
}
