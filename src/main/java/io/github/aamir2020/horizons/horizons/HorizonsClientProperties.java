package io.github.aamir2020.horizons.horizons;

import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("horizons.client")
public record HorizonsClientProperties(
        URI baseUrl,
        @NotBlank String userAgent,
        Duration connectTimeout,
        Duration readTimeout) {

    private static final URI DEFAULT_BASE_URL =
            URI.create("https://ssd.jpl.nasa.gov/api/horizons.api");
    private static final String DEFAULT_USER_AGENT = "horizons-structured-api/0.1";
    private static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    public HorizonsClientProperties {
        baseUrl = baseUrl == null ? DEFAULT_BASE_URL : baseUrl;
        userAgent = userAgent == null ? DEFAULT_USER_AGENT : userAgent;
        connectTimeout = connectTimeout == null ? DEFAULT_CONNECT_TIMEOUT : connectTimeout;
        readTimeout = readTimeout == null ? DEFAULT_READ_TIMEOUT : readTimeout;

        if (!connectTimeout.isPositive()) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (!readTimeout.isPositive()) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
    }
}
