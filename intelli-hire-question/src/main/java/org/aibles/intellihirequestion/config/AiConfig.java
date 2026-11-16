package org.aibles.intellihirequestion.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.aibles.intellihirequestion.service.ai.AiProvider;
import org.aibles.intellihirequestion.service.ai.impl.OpenRouterProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Creates the single AiProvider bean (same pattern as resume-service). Only OpenRouter-compatible chat APIs
 * exist today. The service starts without an API key; /generate then fails with QUE_020.
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    @Bean
    public AiProvider aiProvider(AiProperties props, RestClient.Builder builder) {
        if (!"openrouter".equalsIgnoreCase(props.provider())) {
            throw new IllegalStateException("Unsupported application.ai.provider '" + props.provider()
                    + "': only 'openrouter' is implemented");
        }
        AiProperties.OpenRouter openrouter = props.openrouter();
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(openrouter.timeoutSeconds()));
        RestClient restClient = builder.clone().baseUrl(openrouter.baseUrl()).requestFactory(factory).build();
        return new OpenRouterProvider(restClient, openrouter, Thread::sleep);
    }
}
