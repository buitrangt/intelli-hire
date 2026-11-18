package org.aibles.intellihirequestion.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI questionOpenApi() {
        return new OpenAPI().info(new Info()
                .title("IntelliHire Question Service")
                .description("Question bank, rubrics, moderation, random selection and AI generation")
                .version("1.0.0"));
    }
}
