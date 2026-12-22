package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class AverageByUnitStrategy implements MetricStrategy {

    @Override
    public void calculate(List<MetricRecord> records, MetricAnalysisResult result) {
        Map<String, Double> sumByUnit = new HashMap<>();
        Map<String, Integer> countByUnit = new HashMap<>();

        for (MetricRecord record : records) {
            String unitName = record.getUnit().name();
            sumByUnit.put(unitName, sumByUnit.getOrDefault(unitName, 0.0) + record.getValue());
            countByUnit.put(unitName, countByUnit.getOrDefault(unitName, 0) + 1);
        }

        Map<String, Double> avgByUnit = new HashMap<>();
        for (String unit : sumByUnit.keySet()) {
            double sum = sumByUnit.get(unit);
            int count = countByUnit.get(unit);
            avgByUnit.put(unit, sum / count);
        }

        result.setAvgByUnit(avgByUnit);
    }
}
