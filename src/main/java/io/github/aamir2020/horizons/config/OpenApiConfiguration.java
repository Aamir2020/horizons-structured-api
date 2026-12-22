package io.github.aamir2020.horizons.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    OpenAPI horizonsOpenApi() {
        return new OpenAPI().info(
                new Info()
                        .title("Horizons Structured API")
                        .description("A typed REST facade for NASA/JPL Horizons.")
                        .version("v1"));
    }
}
