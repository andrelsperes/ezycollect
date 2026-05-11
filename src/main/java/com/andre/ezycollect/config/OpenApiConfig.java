package com.andre.ezycollect.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ezycollectOpenAPI() {
        return new OpenAPI().info(new Info()
            .title("ezycollect Payments API")
            .version("0.0.1")
            .description("Tokenized payments and resilient webhook delivery.")
            .contact(new Contact().name("Andre Peres").email("andreluis.peres@gmail.com")));
    }
}
