package io.github.aamir2020.horizons.horizons

import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.net.URI
import java.time.Duration

@Validated
@ConfigurationProperties("horizons.client")
data class HorizonsClientProperties(
    val baseUrl: URI = URI.create("https://ssd.jpl.nasa.gov/api/horizons.api"),
    @field:NotBlank
    val userAgent: String = "horizons-structured-api/0.1",
    val connectTimeout: Duration = Duration.ofSeconds(DEFAULT_CONNECT_TIMEOUT_SECONDS),
    val readTimeout: Duration = Duration.ofSeconds(DEFAULT_READ_TIMEOUT_SECONDS),
) {
    init {
        require(connectTimeout.isPositive()) { "connectTimeout must be positive" }
        require(readTimeout.isPositive()) { "readTimeout must be positive" }
    }

    private companion object {
        const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 5L
        const val DEFAULT_READ_TIMEOUT_SECONDS = 30L
    }
}
