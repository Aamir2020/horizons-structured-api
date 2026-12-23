package io.github.aamir2020.horizons.horizons;

import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class HorizonsErrorDetector {
    public Optional<String> detect(JsonNode payload) {
        if (!payload.hasNonNull("error")) {
            return Optional.empty();
        }

        JsonNode errorNode = payload.get("error");
        if (!errorNode.isString()) {
            throw new HorizonsFormatException("Horizons error field is not textual");
        }
        String error = errorNode.stringValue().trim();
        return error.isEmpty() ? Optional.empty() : Optional.of(error);
    }
}
