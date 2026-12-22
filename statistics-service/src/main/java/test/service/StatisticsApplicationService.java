package test.service;
import org.springframework.stereotype.Service;
import test.analysis.Analyzer;
import test.analysis.MetricAnalysisResult;
import test.exception.InvalidRecordException;
import test.model.MetricRecord;
import test.report.ReportBuilder;
import test.repository.StatisticsRepository;
import test.strategy.StrategyRegistry;

import java.util.Collections;
import java.util.List;

@Service
public class StatisticsApplicationService {

    private static final String SUPPORTED_GROUP = "metrics";

    private final StatisticsRepository repository;
    private final StrategyRegistry registry;

    public StatisticsApplicationService(StatisticsRepository repository,
                                        StrategyRegistry registry) {
        this.repository = repository;
        this.registry = registry;
    }

    public long saveRecord(String group, MetricRecord record) {
        validateGroup(group);
        validateRecord(record);
        return repository.save(record);
    }

    public StatisticsReportResult getStatistics(String group, String analysisName, String reportFormat) {
        validateGroup(group);

        Analyzer<MetricRecord, MetricAnalysisResult> analyzer =
                registry.getAnalyzer(group, analysisName);
        ReportBuilder<MetricAnalysisResult> reportBuilder =
                registry.getReportBuilder(group, reportFormat);

        List<MetricRecord> records = repository.findAll();

        MetricAnalysisResult analysisResult = analyzer.analyze(records);
        analysisResult.setParseContext(records.size(), records.size(), Collections.emptyList());

        String reportText = reportBuilder.build(analysisResult);

        return new StatisticsReportResult(records.size(), analysisResult, reportText);
    }

    private void validateGroup(String group) {
        if (group == null || !SUPPORTED_GROUP.equalsIgnoreCase(group.trim())) {
            throw new InvalidRecordException(
                    "Недопустимая группа: '" + group + "'. Ожидается '" + SUPPORTED_GROUP + "'."
            );
        }
    }

    private void validateRecord(MetricRecord record) {
        if (record == null) {
            throw new InvalidRecordException("Запись метрики не может быть null");
        }
        if (record.getMetricName() == null || record.getMetricName().isBlank()) {
            throw new InvalidRecordException("Имя метрики не может быть пустым");
        }
        if (record.getMetricName().trim().length() > 255) {
            throw new InvalidRecordException("Имя метрики не должно превышать 255 символов");
        }
        if (!Double.isFinite(record.getValue())) {
            throw new InvalidRecordException("Значение метрики должно быть конечным числом");
        }
        if (record.getUnit() == null) {
            throw new InvalidRecordException("Единица измерения обязательна");
        }
        if (record.getLevel() == null) {
            throw new InvalidRecordException("Уровень важности обязателен");
        }
    }
}
