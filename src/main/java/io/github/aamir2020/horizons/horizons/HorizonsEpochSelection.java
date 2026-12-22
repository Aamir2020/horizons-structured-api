package io.github.aamir2020.horizons.horizons;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public sealed interface HorizonsEpochSelection {
    record Range(Instant start, Instant stop, Duration step) implements HorizonsEpochSelection {
        public Range {
            if (!stop.isAfter(start)) {
                throw new IllegalArgumentException("stop must be after start");
            }
            if (!step.isPositive()) {
                throw new IllegalArgumentException("step must be positive");
            }
        }
    }

    record Explicit(List<Instant> values) implements HorizonsEpochSelection {
        private static final int MAX_EXPLICIT_EPOCHS = 10_000;

        public Explicit {
            values = List.copyOf(values);
            if (values.isEmpty()) {
                throw new IllegalArgumentException("at least one epoch is required");
            }
            if (values.size() > MAX_EXPLICIT_EPOCHS) {
                throw new IllegalArgumentException("at most 10,000 epochs are supported");
            }
        }
    }
}
