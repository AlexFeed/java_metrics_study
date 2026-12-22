package test.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Ответ после успешного сохранения записи метрики в PostgreSQL")
public record CreateRecordResponse(
        @Schema(description = "Идентификатор сохранённой записи", example = "1")
        long id,

        @Schema(description = "Подтверждение приёма записи внутренним сервисом", example = "true")
        boolean accepted
) {
}
