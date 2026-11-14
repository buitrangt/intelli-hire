package org.aibles.intellihireresume.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.minio")
public record MinioProperties(String endpoint, String accessKey, String secretKey, String bucket) {
}