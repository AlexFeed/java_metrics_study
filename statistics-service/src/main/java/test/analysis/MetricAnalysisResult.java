package test.analysis;

import lombok.Getter;
import test.model.InvalidLine;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Getter
public class MetricAnalysisResult implements Serializable {
    private int totalLines;
    private int validLines;
    private int invalidLinesCount;
    private Map<String, Integer> countByUnit;
    private Map<String, Integer> countByLevel;
    private int warningCount;
    private int criticalCount;
    private Map<String, Double> maxByUnit;
    private Map<String, Double> avgByUnit;
    private List<InvalidLine> errorLines;

    public MetricAnalysisResult() {
        this.countByUnit = Collections.emptyMap();
        this.countByLevel = Collections.emptyMap();
        this.maxByUnit = Collections.emptyMap();
        this.avgByUnit = Collections.emptyMap();
        this.errorLines = Collections.emptyList();
    }

    public void setParseContext(int totalLines, int validLines, List<InvalidLine> errorLines) {
        this.totalLines = totalLines;
        this.validLines = validLines;
        this.errorLines = errorLines != null ? Collections.unmodifiableList(errorLines) : Collections.emptyList();
        this.invalidLinesCount = this.errorLines.size();
    }

    public boolean hasValidMetrics() {
        return validLines > 0;
    }

    public int getAttentionCount() {
        return warningCount + criticalCount;
    }

    public void setCountByUnit(Map<String, Integer> countByUnit) {
        this.countByUnit = Collections.unmodifiableMap(countByUnit);
    }

    public void setCountByLevel(Map<String, Integer> countByLevel) {
        this.countByLevel = Collections.unmodifiableMap(countByLevel);
        this.warningCount = countByLevel.getOrDefault("WARNING", 0);
        this.criticalCount = countByLevel.getOrDefault("CRITICAL", 0);
    }

    public void setMaxByUnit(Map<String, Double> maxByUnit) {
        this.maxByUnit = Collections.unmodifiableMap(maxByUnit);
    }

    public void setAvgByUnit(Map<String, Double> avgByUnit) {
        this.avgByUnit = Collections.unmodifiableMap(avgByUnit);
    }
}
