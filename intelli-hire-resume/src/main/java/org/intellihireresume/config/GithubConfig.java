package org.aibles.intellihireresume.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.aibles.intellihireresume.service.github.GithubRepoReader;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(GithubProperties.class)
public class GithubConfig {

    private static final String USER_AGENT = "intellihire-resume-service";

    @Bean
    public GithubRepoReader githubRepoReader(GithubProperties props, RestClient.Builder builder) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(props.timeoutSeconds()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(props.timeoutSeconds()));

        RestClient.Builder base = builder.requestFactory(factory).defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT);
        RestClient.Builder apiBuilder = base.clone().baseUrl(props.apiUrl())
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json");
        if (props.hasToken()) {
            apiBuilder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.token());
        }
        return new GithubRepoReader(apiBuilder.build(), base.clone().build(), props);
    }
}
