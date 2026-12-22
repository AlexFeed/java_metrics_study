package test.analysis;

import org.springframework.stereotype.Component;
import test.model.MetricRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CountByLevelStrategy implements MetricStrategy {

    @Override
    public void calculate(List<MetricRecord> records, MetricAnalysisResult result) {
        Map<String, Integer> countByLevel = new HashMap<>();

        for (MetricRecord record : records) {
            String levelName = record.getLevel().name();
            countByLevel.put(levelName, countByLevel.getOrDefault(levelName, 0) + 1);
        }

        result.setCountByLevel(countByLevel);
    }
}
