package test.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import test.analysis.Analyzer;
import test.analysis.MetricAnalysisResult;
import test.mapper.MetricProtoMapper;
import test.model.MetricRecord;
import test.report.ReportBuilder;
import test.repository.StatisticsRepository;
import test.strategy.StrategyRegistry;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Серверная реализация gRPC-сервиса статистики.
 */
public class StatisticsGrpcService extends StatisticsServiceGrpc.StatisticsServiceImplBase {

    private final StatisticsRepository repository;
    private final StrategyRegistry registry;
    private final MetricProtoMapper mapper;

    public StatisticsGrpcService(StatisticsRepository repository,
                                 StrategyRegistry registry,
                                 MetricProtoMapper mapper) {
        this.repository = repository;
        this.registry = registry;
        this.mapper = mapper;
    }

    @Override
    public void sendRecord(SendRecordRequest request, StreamObserver<SendRecordResponse> responseObserver) {
        try {
            // 1. Проверка группы
            if (!"metrics".equalsIgnoreCase(request.getGroup())) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Недопустимая группа проекта: '" + request.getGroup() + "'. Ожидается 'metrics'.")
                        .asRuntimeException());
                return;
            }

            // 2. Проверка наличия записи
            if (!request.hasRecord()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("В запросе отсутствует запись метрики (поле record).")
                        .asRuntimeException());
                return;
            }

            // 3. Преобразование protobuf
            MetricRecord record = mapper.fromProto(request.getRecord());

            // 4. сохранение в памяти
            repository.add(record);

            // 5. Ответ
            SendRecordResponse response = SendRecordResponse.newBuilder()
                    .setAccepted(true)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Ошибка валидации записи: " + e.getMessage())
                    .asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Внутренняя ошибка сервера: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getStatistics(StatisticsRequest request, StreamObserver<StatisticsResponse> responseObserver) {
        try {
            // 1. Проверка группы
            if (!"metrics".equalsIgnoreCase(request.getGroup())) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Недопустимая группа проекта: '" + request.getGroup() + "'. Ожидается 'metrics'.")
                        .asRuntimeException());
                return;
            }

            // 2. Поиск Analyzer и ReportBuilder в StrategyRegistry
            Analyzer<MetricRecord, MetricAnalysisResult> analyzer =
                    registry.getAnalyzer(request.getGroup(), request.getAnalysis());

            ReportBuilder<MetricAnalysisResult> reportBuilder =
                    registry.getReportBuilder(request.getGroup(), request.getReportFormat());

            // 3. Получение всех накопленных записей
            List<MetricRecord> records = repository.getAll();

            // 4. Анализ данных выбранной стратегией
            MetricAnalysisResult result = analyzer.analyze(records);
            result.setParseContext(records.size(), records.size(), Collections.emptyList());

            // 5. Построение отчёта выбранным построителем
            String reportText = reportBuilder.build(result);

            // 6. Формирование ответа StatisticsResponse
            StatisticsResponse.Builder responseBuilder = StatisticsResponse.newBuilder()
                    .setTotalRecords(records.size())
                    .setReportText(reportText);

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

        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Внутренняя ошибка формирования статистики: " + e.getMessage())
                    .asRuntimeException());
        }
    }
}
