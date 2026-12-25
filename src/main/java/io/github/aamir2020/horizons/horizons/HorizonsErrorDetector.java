package io.github.aamir2020.horizons.horizons;

import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class HorizonsErrorDetector {
    public Optional<String> detect(JsonNode payload) {
        if (!payload.hasNonNull("error")) {
            JsonNode result = payload.get("result");
            if (result != null && result.isString() && !result.stringValue().contains("$SOE")) {
                String report = result.stringValue();
                if (classify(report) != ErrorKind.INVALID_QUERY) {
                    return Optional.of(report);
                }
            }
            return Optional.empty();
        }

        JsonNode errorNode = payload.get("error");
        if (!errorNode.isString()) {
            throw new HorizonsFormatException("Horizons error field is not textual");
        }
        String error = errorNode.stringValue().trim();
        return error.isEmpty() ? Optional.empty() : Optional.of(error);
    }

    public enum ErrorKind {
        NOT_FOUND, AMBIGUOUS, INVALID_QUERY
    }

    public static ErrorKind classify(String error) {
        String message = error.toLowerCase(Locale.ROOT);
        if (message.contains("no matches") || message.contains("not found")
                || message.contains("cannot find") || message.contains("no match found")) {
            return ErrorKind.NOT_FOUND;
        }
        if (message.contains("multiple matches") || message.contains("ambiguous")
                || message.contains("multiple major-bodies") || message.contains("multiple major bodies")
                || message.contains("matching small-bodies") || message.contains("matches found")) {
            return ErrorKind.AMBIGUOUS;
        }
        return ErrorKind.INVALID_QUERY;
    }
}
