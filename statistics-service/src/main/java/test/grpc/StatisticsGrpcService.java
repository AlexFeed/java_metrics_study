package test.grpc;

import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import test.analysis.MetricAnalysisResult;
import test.exception.DatabaseOperationException;
import test.exception.DatabaseUnavailableException;
import test.exception.InvalidRecordException;
import test.exception.UnknownStrategyException;
import test.mapper.MetricProtoMapper;
import test.model.MetricRecord;
import test.service.StatisticsApplicationService;
import test.service.StatisticsReportResult;

import java.util.Map;

@Slf4j
@Component
public class StatisticsGrpcService extends StatisticsServiceGrpc.StatisticsServiceImplBase {

    public static final Metadata.Key<String> ERROR_CODE_KEY =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    private final StatisticsApplicationService service;
    private final MetricProtoMapper mapper;

    public StatisticsGrpcService(StatisticsApplicationService service,
                                 MetricProtoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Override
    public void sendRecord(SendRecordRequest request, StreamObserver<SendRecordResponse> responseObserver) {
        try {
            if (!request.hasRecord()) {
                throw new InvalidRecordException("В запросе отсутствует запись метрики (поле record).");
            }

            MetricRecord record = mapper.fromProto(request.getRecord());
            long savedId = service.saveRecord(request.getGroup(), record);

            SendRecordResponse response = SendRecordResponse.newBuilder()
                    .setAccepted(true)
                    .setId(savedId)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(toGrpcException(e));
        }
    }

    @Override
    public void getStatistics(StatisticsRequest request, StreamObserver<StatisticsResponse> responseObserver) {
        try {
            StatisticsReportResult report = service.getStatistics(
                    request.getGroup(),
                    request.getAnalysis(),
                    request.getReportFormat()
            );

            MetricAnalysisResult result = report.analysisResult();

            StatisticsResponse.Builder responseBuilder = StatisticsResponse.newBuilder()
                    .setTotalRecords(report.totalRecords())
                    .setReportText(report.reportText());

            if (result.getCountByUnit() != null) {
                for (Map.Entry<String, Integer> entry : result.getCountByUnit().entrySet()) {
                    responseBuilder.putCountByUnit(entry.getKey(), entry.getValue().longValue());
                }
            }
            if (result.getCountByLevel() != null) {
                for (Map.Entry<String, Integer> entry : result.getCountByLevel().entrySet()) {
                    responseBuilder.putCountByLevel(entry.getKey(), entry.getValue().longValue());
                }
            }
            if (result.getMaxByUnit() != null) {
                for (Map.Entry<String, Double> entry : result.getMaxByUnit().entrySet()) {
                    responseBuilder.putMaxByUnit(entry.getKey(), entry.getValue());
                }
            }
            if (result.getAvgByUnit() != null) {
                for (Map.Entry<String, Double> entry : result.getAvgByUnit().entrySet()) {
                    responseBuilder.putAvgByUnit(entry.getKey(), entry.getValue());
                }
            }

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(toGrpcException(e));
        }
    }

    private StatusRuntimeException toGrpcException(Exception e) {
        if (e instanceof InvalidRecordException) {
            return buildError(Status.INVALID_ARGUMENT, ErrorCode.INVALID_RECORD, e.getMessage());
        }
        if (e instanceof UnknownStrategyException) {
            return buildError(Status.INVALID_ARGUMENT, ErrorCode.UNKNOWN_STRATEGY, e.getMessage());
        }
        if (e instanceof DatabaseUnavailableException) {
            log.error("PostgreSQL недоступна при обработке gRPC-запроса", e);
            return buildError(Status.UNAVAILABLE, ErrorCode.DATABASE_UNAVAILABLE, "База данных временно недоступна");
        }
        if (e instanceof DatabaseOperationException) {
            log.error("Ошибка SQL-логики при обработке gRPC-запроса", e);
            return buildError(Status.INTERNAL, ErrorCode.INTERNAL_ERROR, "Внутренняя ошибка работы с данными");
        }
        log.error("Непредвиденная ошибка в gRPC-сервисе", e);
        return buildError(Status.INTERNAL, ErrorCode.INTERNAL_ERROR, "Внутренняя ошибка сервера");
    }

    private StatusRuntimeException buildError(Status status, ErrorCode errorCode, String description) {
        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE_KEY, errorCode.name());
        return status.withDescription(description).asRuntimeException(trailers);
    }
}
