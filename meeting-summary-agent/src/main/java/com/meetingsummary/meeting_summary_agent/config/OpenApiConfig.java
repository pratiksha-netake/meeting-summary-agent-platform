package com.meetingsummary.meeting_summary_agent.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI meetingSummaryOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Meeting Summary Agent API")
                        .version("1.0.0")
                        .description(
                                "REST API for meeting management, "
                                + "AI-generated summaries, action items, "
                                + "PDF reports and dashboard statistics."
                        )
                        .contact(new Contact()
                                .name("Meeting Summary Agent")))
                .addSecurityItem(
                        new SecurityRequirement()
                                .addList("bearerAuth")
                )
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        "bearerAuth",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                )
                );
    }
}