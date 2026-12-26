package meeting_ai_service.meeting_ai_service.config;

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
    public OpenAPI meetingAiOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Meeting AI Service API")
                        .version("1.0.0")
                        .description("Kafka-driven AI worker and internal REST endpoint for Google Gemini meeting summarization.")
                        .contact(new Contact().name("Meeting Summary Agent")))
                .addSecurityItem(new SecurityRequirement().addList("internalApiKey"))
                .components(new Components()
                        .addSecuritySchemes(
                                "internalApiKey",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Internal-Api-Key")
                        ));
    }
}