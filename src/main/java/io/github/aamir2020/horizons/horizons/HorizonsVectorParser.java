package io.github.aamir2020.horizons.horizons;

import io.github.aamir2020.horizons.ephemeris.api.CartesianVector;
import io.github.aamir2020.horizons.ephemeris.api.EphemerisSource;
import io.github.aamir2020.horizons.ephemeris.api.ResolvedEphemerisObject;
import io.github.aamir2020.horizons.ephemeris.api.StateVector;
import io.github.aamir2020.horizons.ephemeris.api.VectorEphemerisResponse;
import io.github.aamir2020.horizons.ephemeris.api.VectorUnitMetadata;
import io.github.aamir2020.horizons.ephemeris.domain.DistanceUnit;
import io.github.aamir2020.horizons.ephemeris.domain.ReferenceFrame;
import io.github.aamir2020.horizons.ephemeris.domain.ReferencePlane;
import io.github.aamir2020.horizons.ephemeris.domain.TimeScale;
import io.github.aamir2020.horizons.ephemeris.domain.VectorCorrection;
import io.github.aamir2020.horizons.ephemeris.domain.VelocityUnit;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class HorizonsVectorParser {
    private static final String START_MARKER = "$$SOE";
    private static final String END_MARKER = "$$EOE";
    private static final Pattern OBJECT_DESCRIPTION =
            Pattern.compile("^(.+)\\s+\\(([^()]*)\\)(?:\\s+\\{.*)?$");

    private final ObjectMapper objectMapper;
    private final HorizonsErrorDetector errorDetector;

    public HorizonsVectorParser(
            ObjectMapper objectMapper,
            HorizonsErrorDetector errorDetector) {
        this.objectMapper = objectMapper;
        this.errorDetector = errorDetector;
    }

    public VectorEphemerisResponse parse(String rawResponse) {
        JsonNode payload = parsePayload(rawResponse);
        errorDetector.detect(payload).ifPresent(error -> {
            throw new HorizonsUpstreamErrorException(error);
        });

        JsonNode resultNode = payload.get("result");
        if (resultNode == null || !resultNode.isString()) {
            throw new HorizonsFormatException("Horizons response is missing a textual result field");
        }

        JsonNode signature = payload.get("signature");
        if (signature == null || !signature.isObject()) {
            throw new HorizonsFormatException("Horizons response is missing signature metadata");
        }

        String result = resultNode.stringValue();
        List<String> lines = result.lines().toList();
        List<StateVector> states = parseStates(lines);

        String referenceDescription = metadataValue(lines, "Reference frame");
        String outputType = metadataValue(lines, "Output type");
        String outputUnits = metadataValue(lines, "Output units");
        String startTime = metadataValue(lines, "Start time");

        return new VectorEphemerisResponse(
                parseObject(metadataValue(lines, "Target body name"), "target"),
                parseObject(metadataValue(lines, "Center body name"), "center"),
                parseReferenceFrame(referenceDescription),
                parseReferencePlane(referenceDescription),
                parseTimeScale(startTime),
                parseCorrection(outputType),
                parseUnits(outputUnits),
                states,
                new EphemerisSource(
                        requiredText(signature, "source"),
                        requiredText(signature, "version")),
                List.of());
    }

    private JsonNode parsePayload(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new HorizonsFormatException("Horizons response body is empty");
        }
        try {
            JsonNode payload = objectMapper.readTree(rawResponse);
            if (payload == null || !payload.isObject()) {
                throw new HorizonsFormatException("Horizons response root is not a JSON object");
            }
            return payload;
        } catch (JacksonException exception) {
            throw new HorizonsFormatException("Horizons response is not valid JSON", exception);
        }
    }

    private List<StateVector> parseStates(List<String> lines) {
        int startIndex = markerIndex(lines, START_MARKER);
        int endIndex = markerIndex(lines, END_MARKER);
        if (startIndex >= endIndex) {
            throw new HorizonsFormatException("Horizons ephemeris markers are out of order");
        }

        List<StateVector> states = new ArrayList<>();
        for (int index = startIndex + 1; index < endIndex; index++) {
            String line = lines.get(index).trim();
            if (!line.isEmpty()) {
                states.add(parseState(line));
            }
        }
        if (states.isEmpty()) {
            throw new HorizonsFormatException("Horizons ephemeris contains no state records");
        }
        return List.copyOf(states);
    }

    private StateVector parseState(String record) {
        List<String> fields = new ArrayList<>(Arrays.asList(record.split(",", -1)));
        fields.replaceAll(String::trim);
        while (!fields.isEmpty() && fields.getLast().isEmpty()) {
            fields.removeLast();
        }
        if (fields.size() < 8) {
            throw new HorizonsFormatException(
                    "Horizons state record has " + fields.size() + " fields; expected at least 8");
        }

        return new StateVector(
                requiredText(fields, 1, "epoch"),
                requiredNumber(fields, 0, "Julian date"),
                new CartesianVector(
                        requiredNumber(fields, 2, "X"),
                        requiredNumber(fields, 3, "Y"),
                        requiredNumber(fields, 4, "Z")),
                new CartesianVector(
                        requiredNumber(fields, 5, "VX"),
                        requiredNumber(fields, 6, "VY"),
                        requiredNumber(fields, 7, "VZ")),
                optionalNumber(fields, 9, "range"),
                optionalNumber(fields, 10, "range rate"));
    }

    private int markerIndex(List<String> lines, String marker) {
        for (int index = 0; index < lines.size(); index++) {
            if (marker.equals(lines.get(index).trim())) {
                return index;
            }
        }
        throw new HorizonsFormatException("Horizons result is missing " + marker);
    }

    private String metadataValue(List<String> lines, String label) {
        Pattern metadataPattern = Pattern.compile("^" + Pattern.quote(label) + "\\s*:\\s*(.+)$");
        for (String line : lines) {
            Matcher matcher = metadataPattern.matcher(line.trim());
            if (matcher.matches()) {
                return matcher.group(1).trim();
            }
        }
        throw new HorizonsFormatException("Horizons result is missing " + label + " metadata");
    }

    private ResolvedEphemerisObject parseObject(String description, String kind) {
        Matcher matcher = OBJECT_DESCRIPTION.matcher(description);
        if (!matcher.matches()) {
            throw new HorizonsFormatException("Unable to parse Horizons " + kind + " metadata");
        }
        return new ResolvedEphemerisObject(matcher.group(2).trim(), matcher.group(1).trim());
    }

    private ReferenceFrame parseReferenceFrame(String description) {
        String normalized = description.toUpperCase(Locale.ROOT);
        if (normalized.contains("B1950")) {
            return ReferenceFrame.B1950;
        }
        if (normalized.contains("ICRF")) {
            return ReferenceFrame.ICRF;
        }
        if (normalized.contains("ECLIPTIC") || normalized.contains("BODY")) {
            return ReferenceFrame.ICRF;
        }
        throw new HorizonsFormatException("Unsupported Horizons reference frame: " + description);
    }

    private ReferencePlane parseReferencePlane(String description) {
        String normalized = description.toUpperCase(Locale.ROOT);
        if (normalized.contains("ECLIPTIC")) {
            return ReferencePlane.ECLIPTIC;
        }
        if (normalized.contains("BODY")) {
            return ReferencePlane.BODY_EQUATOR;
        }
        return ReferencePlane.FRAME;
    }

    private TimeScale parseTimeScale(String startTime) {
        String normalized = startTime.toUpperCase(Locale.ROOT);
        if (normalized.endsWith("TDB")) {
            return TimeScale.TDB;
        }
        if (normalized.endsWith("UT") || normalized.endsWith("UTC") || normalized.endsWith("UT~")) {
            return TimeScale.UTC;
        }
        throw new HorizonsFormatException("Unsupported Horizons time scale: " + startTime);
    }

    private VectorCorrection parseCorrection(String outputType) {
        String normalized = outputType.toUpperCase(Locale.ROOT);
        if (normalized.contains("LT+S") || normalized.contains("STELLAR")) {
            return VectorCorrection.LT_PLUS_S;
        }
        if (normalized.contains("LIGHT-TIME") || normalized.startsWith("LT")) {
            return VectorCorrection.LT;
        }
        if (normalized.contains("GEOMETRIC")) {
            return VectorCorrection.NONE;
        }
        throw new HorizonsFormatException("Unsupported Horizons correction type: " + outputType);
    }

    private VectorUnitMetadata parseUnits(String outputUnits) {
        return switch (outputUnits.toUpperCase(Locale.ROOT)) {
            case "KM-S" -> new VectorUnitMetadata(
                    DistanceUnit.KILOMETER,
                    VelocityUnit.KILOMETERS_PER_SECOND,
                    DistanceUnit.KILOMETER,
                    VelocityUnit.KILOMETERS_PER_SECOND);
            case "KM-D" -> new VectorUnitMetadata(
                    DistanceUnit.KILOMETER,
                    VelocityUnit.KILOMETERS_PER_DAY,
                    DistanceUnit.KILOMETER,
                    VelocityUnit.KILOMETERS_PER_DAY);
            case "AU-D" -> new VectorUnitMetadata(
                    DistanceUnit.ASTRONOMICAL_UNIT,
                    VelocityUnit.ASTRONOMICAL_UNITS_PER_DAY,
                    DistanceUnit.ASTRONOMICAL_UNIT,
                    VelocityUnit.ASTRONOMICAL_UNITS_PER_DAY);
            default -> throw new HorizonsFormatException("Unsupported Horizons units: " + outputUnits);
        };
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString() || value.stringValue().isBlank()) {
            throw new HorizonsFormatException("Horizons signature is missing " + field);
        }
        return value.stringValue();
    }

    private String requiredText(List<String> fields, int index, String name) {
        if (index >= fields.size() || fields.get(index).isBlank()) {
            throw new HorizonsFormatException("Horizons state record is missing " + name);
        }
        return fields.get(index);
    }

    private BigDecimal requiredNumber(List<String> fields, int index, String name) {
        BigDecimal value = optionalNumber(fields, index, name);
        if (value == null) {
            throw new HorizonsFormatException("Horizons state record has unavailable " + name);
        }
        return value;
    }

    private BigDecimal optionalNumber(List<String> fields, int index, String name) {
        if (index >= fields.size()) {
            return null;
        }
        String value = fields.get(index);
        if (value.isBlank() || "n.a.".equalsIgnoreCase(value) || "n/a".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new HorizonsFormatException(
                    "Horizons state record has invalid " + name + ": " + value,
                    exception);
        }
    }
}
