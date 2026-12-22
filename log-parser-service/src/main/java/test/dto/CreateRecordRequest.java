package test.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Запрос на сохранение записи метрики")
public record CreateRecordRequest(
        @Schema(description = "Группа проекта", example = "metrics", defaultValue = "metrics")
        String group,

        @NotBlank(message = "Имя метрики не может быть пустым")
        @Size(max = 255, message = "Имя метрики не должно превышать 255 символов")
        @Schema(description = "Имя метрики", example = "cpu_load", maxLength = 255, requiredMode = Schema.RequiredMode.REQUIRED)
        String metricName,

        @NotNull(message = "Значение метрики обязательно")
        @Schema(description = "Числовое значение метрики", example = "75.5", requiredMode = Schema.RequiredMode.REQUIRED)
        Double value,

        @NotBlank(message = "Единица измерения обязательна")
        @Schema(description = "Единица измерения", example = "percent", allowableValues = {"ms", "percent", "mb", "count"}, requiredMode = Schema.RequiredMode.REQUIRED)
        String unit,

        @NotBlank(message = "Уровень важности обязателен")
        @Schema(description = "Уровень важности", example = "WARNING", allowableValues = {"NORMAL", "WARNING", "CRITICAL"}, requiredMode = Schema.RequiredMode.REQUIRED)
        String level
) {
}
