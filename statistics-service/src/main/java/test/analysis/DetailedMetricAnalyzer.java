package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.List;

@Component
public class DetailedMetricAnalyzer implements Analyzer<MetricRecord, MetricAnalysisResult> {

    private final List<MetricStrategy> strategies;

    public DetailedMetricAnalyzer(CountByUnitStrategy countByUnitStrategy,
                                  CountByLevelStrategy countByLevelStrategy,
                                  MaxByUnitStrategy maxByUnitStrategy,
                                  AverageByUnitStrategy averageByUnitStrategy) {
        this.strategies = List.of(
                countByUnitStrategy,
                countByLevelStrategy,
                maxByUnitStrategy,
                averageByUnitStrategy
        );
    }

    @Override
    public String getGroup() {
        return "metrics";
    }

    @Override
    public String getName() {
        return "detailed";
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
