package com.investview.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 / Swagger UI configuration with Bearer JWT authentication support.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI investViewOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("InvestView / Portfolio Candle API")
                        .version("1.0.0")
                        .description("REST APIs for stock search, portfolio holdings management, "
                                + "Yahoo Finance market data sync, and synthetic-ETF OHLC candlestick charts."))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT token returned from /api/v1/auth/login or /api/v1/auth/register")));
    }
}
