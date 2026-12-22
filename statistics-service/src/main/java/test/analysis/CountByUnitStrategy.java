package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CountByUnitStrategy implements MetricStrategy {

    @Override
    public void calculate(List<MetricRecord> records, MetricAnalysisResult result) {
        Map<String, Integer> countByUnit = new HashMap<>();

        for (MetricRecord record : records) {
            String unitName = record.getUnit().name();
            countByUnit.put(unitName, countByUnit.getOrDefault(unitName, 0) + 1);
        }

        result.setCountByUnit(countByUnit);
    }
}
