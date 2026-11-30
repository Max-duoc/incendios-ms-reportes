package cl.duoc.incendios.reportes.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.sqs")
public record SqsProperties(boolean enabled, String queueUrl, String region, String endpoint) {
}
