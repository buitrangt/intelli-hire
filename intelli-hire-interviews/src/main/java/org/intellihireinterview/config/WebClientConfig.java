package org.intellihireinterview.config;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Value("${question-service.base-url}")
    private String questionServiceBaseUrl;

    @Value("${grading-service.base-url}")
    private String gradingServiceBaseUrl;

    /** Grading one answer calls the LLM (30s timeout, one retry), so allow more than the other clients. */
    @Value("${grading-service.timeout:75s}")
    private Duration gradingTimeout;

    @Bean
    @Primary
    public WebClient questionWebClient() {
        HttpClient httpClient = HttpClient.create()
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3000)
            .responseTimeout(Duration.ofSeconds(5));

        return WebClient.builder()
            .baseUrl(questionServiceBaseUrl)
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .build();
    }

    @Bean
    public WebClient gradingWebClient() {
        HttpClient httpClient = HttpClient.create()
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3000)
            .responseTimeout(gradingTimeout);

        return WebClient.builder()
            .baseUrl(gradingServiceBaseUrl)
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .build();
    }
}
