package org.aibles.intellihireresume.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.aibles.intellihireresume.service.ai.AiProvider;
import org.aibles.intellihireresume.service.ai.impl.OpenRouterProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Creates the single AiProvider bean. Only OpenRouter exists today; another provider would be a
 * second implementation picked here by {@code application.ai.provider}.
 * The service starts without an API key; AI calls then fail with AI_001.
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
        RestClient restClient = builder.baseUrl(openrouter.baseUrl()).requestFactory(factory).build();
        return new OpenRouterProvider(restClient, openrouter, Thread::sleep);
    }
}
