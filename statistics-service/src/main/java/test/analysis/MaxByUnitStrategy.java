package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MaxByUnitStrategy implements MetricStrategy {

    @Override
    public void calculate(List<MetricRecord> records, MetricAnalysisResult result) {
        Map<String, Double> maxByUnit = new HashMap<>();

        for (MetricRecord record : records) {
            String unitName = record.getUnit().name();
            double currentValue = record.getValue();
            maxByUnit.merge(unitName, currentValue, Math::max);
        }

        result.setMaxByUnit(maxByUnit);
    }
}
