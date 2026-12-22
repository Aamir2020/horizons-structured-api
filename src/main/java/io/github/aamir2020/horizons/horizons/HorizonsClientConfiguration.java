package io.github.aamir2020.horizons.horizons;

import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HorizonsClientProperties.class)
public class HorizonsClientConfiguration {
    @Bean
    HorizonsQueryMapper horizonsQueryMapper() {
        return new HorizonsQueryMapper();
    }

    @Bean
    RestClient horizonsRestClient(HorizonsClientProperties properties) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        return RestClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Bean
    HorizonsClient horizonsClient(
            RestClient horizonsRestClient,
            HorizonsQueryMapper queryMapper) {
        return new HorizonsClient(horizonsRestClient, queryMapper);
    }
}
