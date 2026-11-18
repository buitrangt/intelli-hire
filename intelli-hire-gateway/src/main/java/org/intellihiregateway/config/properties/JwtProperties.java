package org.aibles.intellihiregateway.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "application.jwt")
public class JwtProperties {

    private String secret;
    private String issuer = "intellihire-auth";
    private String accessTokenAudience = "intellihire-api";
}
