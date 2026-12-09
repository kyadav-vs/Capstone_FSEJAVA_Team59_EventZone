package com.eventzone.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventZoneOpenApi() {
        return new OpenAPI().info(new Info()
                .title("EventZone API")
                .description("Event ticket booking - FSE Java Capstone, Team 59")
                .version("v1"));
    }
}
