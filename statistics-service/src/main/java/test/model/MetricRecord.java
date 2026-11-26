package test.model;

import lombok.Getter;
import java.io.Serializable;

@Getter
public class MetricRecord implements Serializable {
    private final String metricName;
    private final double value;
    private final MetricUnit unit;
    private final MetricLevel level;

    public MetricRecord(String metricName, double value, MetricUnit unit, MetricLevel level) {
        this.metricName = metricName;
        this.value = value;
        this.unit = unit;
        this.level = level;
    }
}
