package test.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import test.dto.CreateRecordRequest;
import test.dto.CreateRecordResponse;
import test.dto.ErrorResponse;
import test.dto.StatisticsResultDto;
import test.service.MetricsGatewayService;

@RestController
@RequestMapping("/api")
@Tag(name = "Metrics API", description = "Приём записей метрик и получение статистики/отчётов")
public class MetricsController {

    private final MetricsGatewayService gatewayService;

    public MetricsController(MetricsGatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @PostMapping("/records")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Сохранить запись метрики",
            description = "Валидирует запись метрики, передаёт её по gRPC во внутренний сервис и возвращает 201 Created с идентификатором записи после подтверждения сохранения в PostgreSQL."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Запись успешно сохранена в PostgreSQL",
                    content = @Content(schema = @Schema(implementation = CreateRecordResponse.class))),
            @ApiResponse(responseCode = "400", description = "Некорректная запись метрики",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Недоступен внутренний gRPC-сервис (GRPC_UNAVAILABLE) или PostgreSQL (DATABASE_UNAVAILABLE)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "504", description = "Превышено время ожидания ответа от gRPC-сервиса (GRPC_TIMEOUT)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public CreateRecordResponse createRecord(@Valid @RequestBody CreateRecordRequest request) {
        return gatewayService.createRecord(request);
    }

    @GetMapping("/statistics")
    @Operation(
            summary = "Получить статистику и отчёт",
            description = "Запрашивает у внутреннего gRPC-сервиса расчёт статистики и формирование отчёта по данным из PostgreSQL с выбором стратегий Analyzer и ReportBuilder."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Статистика и отчёт успешно сформированы",
                    content = @Content(schema = @Schema(implementation = StatisticsResultDto.class))),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры или неизвестная стратегия",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Недоступен внутренний gRPC-сервис (GRPC_UNAVAILABLE) или PostgreSQL (DATABASE_UNAVAILABLE)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "504", description = "Превышено время ожидания ответа от gRPC-сервиса (GRPC_TIMEOUT)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public StatisticsResultDto getStatistics(
            @Parameter(description = "Стратегия анализа (Analyzer)", example = "detailed", required = true)
            @RequestParam String analysis,
            @Parameter(description = "Стратегия формирования отчёта (ReportBuilder)", example = "standard", required = true)
            @RequestParam String reportFormat,
            @Parameter(description = "Группа стратегий", example = "metrics")
            @RequestParam(defaultValue = "metrics") String group
    ) {
        return gatewayService.getStatistics(group, analysis, reportFormat);
    }
}
