package org.aibles.intellihirequestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code clients.resume.*}: where resume-service lives (it has no context path). */
@ConfigurationProperties(prefix = "clients.resume")
public record ResumeClientProperties(String baseUrl, int timeoutSeconds) {
}
