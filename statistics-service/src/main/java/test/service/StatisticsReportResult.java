package test.service;

import test.analysis.MetricAnalysisResult;

public record StatisticsReportResult(
        long totalRecords,
        MetricAnalysisResult analysisResult,
        String reportText
) {
}
