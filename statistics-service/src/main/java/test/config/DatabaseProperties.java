package test.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.db")
public record DatabaseProperties(
        String url,
        String username,
        String password,
        int connectTimeoutSeconds,
        int socketTimeoutSeconds,
        int queryTimeoutSeconds
) {
}
