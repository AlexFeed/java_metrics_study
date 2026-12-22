package test.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.grpc")
public record GrpcClientProperties(
        String host,
        int port,
        long timeoutSeconds
) {
}
