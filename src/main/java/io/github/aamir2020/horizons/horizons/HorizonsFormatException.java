package io.github.aamir2020.horizons.horizons;

public final class HorizonsFormatException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public HorizonsFormatException(String message) {
        super(message);
    }

    public HorizonsFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
