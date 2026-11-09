package org.aibles.intellihireresume.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI resumeOpenApi() {
        return new OpenAPI().info(new Info()
                .title("IntelliHire Resume Service")
                .description("CV, file, AI parsing and review")
                .version("1.0.0"));
    }
}
