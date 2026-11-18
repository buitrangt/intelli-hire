package org.aibles.intellihirequestion.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.aibles.intellihirequestion.client.ResumeProfileClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(ResumeClientProperties.class)
public class ResumeClientConfig {

    @Bean
    public ResumeProfileClient resumeProfileClient(ResumeClientProperties props, RestClient.Builder builder) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(props.timeoutSeconds()));
        return new ResumeProfileClient(builder.clone().baseUrl(props.baseUrl()).requestFactory(factory).build());
    }
}
