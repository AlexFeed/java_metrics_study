package test.service;

import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import test.dto.CreateRecordRequest;
import test.dto.CreateRecordResponse;
import test.dto.StatisticsResultDto;
import test.exception.GatewayException;
import test.grpc.ErrorCode;
import test.grpc.SendRecordResponse;
import test.grpc.StatisticsGrpcClient;
import test.grpc.StatisticsResponse;
import test.model.MetricLevel;
import test.model.MetricRecord;
import test.model.MetricUnit;

@Slf4j
@Service
public class MetricsGatewayService {

    private static final String DEFAULT_GROUP = "metrics";
    private static final Metadata.Key<String> ERROR_CODE_KEY =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    private final StatisticsGrpcClient grpcClient;

    public MetricsGatewayService(StatisticsGrpcClient grpcClient) {
        this.grpcClient = grpcClient;
    }

    public CreateRecordResponse createRecord(CreateRecordRequest request) {
        String group = resolveGroup(request.group());
        MetricRecord record = validateAndMap(request);

        try {
            SendRecordResponse response = grpcClient.sendRecord(group, record);
            if (!response.getAccepted() || response.getId() <= 0) {
                throw new GatewayException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "INTERNAL_ERROR",
                        "Внутренний сервис не подтвердил сохранение записи"
                );
            }
            return new CreateRecordResponse(response.getId(), response.getAccepted());
        } catch (StatusRuntimeException e) {
            throw mapGrpcException(e);
        }
    }

    public StatisticsResultDto getStatistics(String group, String analysis, String reportFormat) {
        String resolvedGroup = resolveGroup(group);
        if (analysis == null || analysis.isBlank()) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, "UNKNOWN_STRATEGY", "Параметр analysis обязателен");
        }
        if (reportFormat == null || reportFormat.isBlank()) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, "UNKNOWN_STRATEGY", "Параметр reportFormat обязателен");
        }

        try {
            StatisticsResponse response = grpcClient.getStatistics(
                    resolvedGroup,
                    analysis.trim(),
                    reportFormat.trim()
            );
            return new StatisticsResultDto(
                    response.getTotalRecords(),
                    response.getCountByUnitMap(),
                    response.getCountByLevelMap(),
                    response.getMaxByUnitMap(),
                    response.getAvgByUnitMap(),
                    response.getReportText()
            );
        } catch (StatusRuntimeException e) {
            throw mapGrpcException(e);
        }
    }

    private String resolveGroup(String group) {
        return (group == null || group.isBlank()) ? DEFAULT_GROUP : group.trim();
    }

    private MetricRecord validateAndMap(CreateRecordRequest request) {
        if (request.metricName() == null || request.metricName().isBlank()) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, "INVALID_RECORD", "Имя метрики не может быть пустым");
        }
        String trimmedName = request.metricName().trim();
        if (trimmedName.length() > 255) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, "INVALID_RECORD", "Имя метрики не должно превышать 255 символов");
        }
        if (request.value() == null || !Double.isFinite(request.value())) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, "INVALID_RECORD", "Значение метрики должно быть конечным числом");
        }

        MetricUnit unit;
        try {
            unit = MetricUnit.valueOf(request.unit().trim());
        } catch (Exception e) {
            throw new GatewayException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RECORD",
                    "Недопустимая единица измерения: '" + request.unit() + "'. Допустимые значения: ms, percent, mb, count"
            );
        }

        MetricLevel level;
        try {
            level = MetricLevel.valueOf(request.level().trim());
        } catch (Exception e) {
            throw new GatewayException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RECORD",
                    "Недопустимый уровень важности: '" + request.level() + "'. Допустимые значения: NORMAL, WARNING, CRITICAL"
            );
        }

        return new MetricRecord(request.metricName().trim(), request.value(), unit, level);
    }

    private GatewayException mapGrpcException(StatusRuntimeException e) {
        Metadata trailers = e.getTrailers();
        String errorCode = trailers != null ? trailers.get(ERROR_CODE_KEY) : null;
        Status.Code statusCode = e.getStatus().getCode();

        if (ErrorCode.DATABASE_UNAVAILABLE.name().equals(errorCode)) {
            log.warn("gRPC-сервис сообщил о недоступности PostgreSQL");
            return new GatewayException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "DATABASE_UNAVAILABLE",
                    "База данных временно недоступна"
            );
        }

        if (ErrorCode.INVALID_RECORD.name().equals(errorCode)) {
            return new GatewayException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RECORD",
                    safeDescription(e, "Некорректная запись метрики")
            );
        }

        if (ErrorCode.UNKNOWN_STRATEGY.name().equals(errorCode)) {
            return new GatewayException(
                    HttpStatus.BAD_REQUEST,
                    "UNKNOWN_STRATEGY",
                    safeDescription(e, "Запрошенная стратегия анализа или отчёта не найдена")
            );
        }

        if (statusCode == Status.Code.DEADLINE_EXCEEDED) {
            log.warn("Превышен таймаут ожидания ответа от gRPC-сервиса");
            return new GatewayException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "GRPC_TIMEOUT",
                    "Превышено время ожидания ответа от внутреннего gRPC-сервиса"
            );
        }

        if (statusCode == Status.Code.UNAVAILABLE) {
            log.warn("Внутренний gRPC-сервис недоступен");
            return new GatewayException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GRPC_UNAVAILABLE",
                    "Внутренний gRPC-сервис временно недоступен"
            );
        }

        if (statusCode == Status.Code.INVALID_ARGUMENT) {
            return new GatewayException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RECORD",
                    safeDescription(e, "Некорректные входные данные")
            );
        }

        log.error("Ошибка при обращении к внутреннему gRPC-сервису: status={}, errorCode={}", statusCode, errorCode);
        return new GatewayException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "Внутренняя ошибка при обработке запроса"
        );
    }

    private String safeDescription(StatusRuntimeException e, String fallback) {
        String description = e.getStatus().getDescription();
        return (description == null || description.isBlank()) ? fallback : description;
    }
}
