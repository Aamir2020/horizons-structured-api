package io.github.aamir2020.horizons.horizons

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HorizonsClientProperties::class)
class HorizonsClientConfiguration {
    @Bean
    fun horizonsQueryMapper(): HorizonsQueryMapper = HorizonsQueryMapper()

    @Bean
    fun horizonsRestClient(properties: HorizonsClientProperties): RestClient {
        val httpClient =
            HttpClient
                .newBuilder()
                .connectTimeout(properties.connectTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()
        val requestFactory =
            JdkClientHttpRequestFactory(httpClient).apply {
                setReadTimeout(properties.readTimeout)
            }

        return RestClient
            .builder()
            .baseUrl(properties.baseUrl.toString())
            .requestFactory(requestFactory)
            .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent)
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    @Bean
    fun horizonsClient(
        horizonsRestClient: RestClient,
        queryMapper: HorizonsQueryMapper,
    ): HorizonsClient = HorizonsClient(horizonsRestClient, queryMapper)
}
