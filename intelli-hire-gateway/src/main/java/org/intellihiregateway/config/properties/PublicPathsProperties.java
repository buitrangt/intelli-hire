package org.aibles.intellihiregateway.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "application")
public class PublicPathsProperties {

    private List<String> publicPaths = new ArrayList<>();
}
