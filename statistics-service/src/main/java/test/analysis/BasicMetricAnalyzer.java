package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.List;

@Component
public class BasicMetricAnalyzer implements Analyzer<MetricRecord, MetricAnalysisResult> {

    private final List<MetricStrategy> strategies;

    public BasicMetricAnalyzer(CountByUnitStrategy countByUnitStrategy,
                               CountByLevelStrategy countByLevelStrategy) {
        this.strategies = List.of(countByUnitStrategy, countByLevelStrategy);
    }

    @Override
    public String getGroup() {
        return "metrics";
    }

    @Override
    public String getName() {
        return "basic";
    }

    @Override
    public MetricAnalysisResult analyze(List<MetricRecord> records) {
        MetricAnalysisResult result = new MetricAnalysisResult();
        for (MetricStrategy strategy : strategies) {
            strategy.calculate(records, result);
        }
        return result;
    }
}
