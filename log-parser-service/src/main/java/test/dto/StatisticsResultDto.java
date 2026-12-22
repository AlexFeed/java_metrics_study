package test.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Статистика по сохранённым метрикам и сформированный отчёт")
public record StatisticsResultDto(
        @Schema(description = "Общее количество записей в базе данных", example = "5")
        long totalRecords,

        @Schema(description = "Количество записей по единицам измерения")
        Map<String, Long> countByUnit,

        @Schema(description = "Количество записей по уровням важности")
        Map<String, Long> countByLevel,

        @Schema(description = "Максимальные значения по единицам измерения")
        Map<String, Double> maxByUnit,

        @Schema(description = "Средние значения по единицам измерения")
        Map<String, Double> avgByUnit,

        @Schema(description = "Текстовый отчёт, сформированный выбранным ReportBuilder")
        String reportText
) {
}
