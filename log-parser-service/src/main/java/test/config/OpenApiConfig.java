package test.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI metricsGatewayOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Metrics HTTP API Gateway")
                        .version("1.0.0")
                        .description("HTTP API шлюз для приёма метрик и получения статистики через внутренний gRPC-сервис и PostgreSQL."));
    }
}
