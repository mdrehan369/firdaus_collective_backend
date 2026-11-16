package com.firdauscollective.backend.core;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI firdausCollectiveOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Firdaus Collective Backend API")
                        .version("1.0.0")
                        .description("REST API for Firdaus Collective."));
    }
}
