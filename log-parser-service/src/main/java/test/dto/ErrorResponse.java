package test.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Единый формат ответа об ошибке")
public record ErrorResponse(
        @Schema(description = "Машинно-читаемый код ошибки", example = "GRPC_UNAVAILABLE")
        String code,

        @Schema(description = "Понятное описание ошибки без внутренних деталей", example = "Внутренний gRPC-сервис временно недоступен")
        String message,

        @Schema(description = "Время возникновения ошибки в UTC")
        Instant timestamp
) {
    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, Instant.now());
    }
}
