package test.report;

import org.springframework.stereotype.Component;
import test.analysis.MetricAnalysisResult;
import test.model.InvalidLine;

import java.util.Locale;
import java.util.Map;

@Component
public class StandardMetricReportBuilder implements ReportBuilder<MetricAnalysisResult> {

    @Override
    public String getGroup() {
        return "metrics";
    }

    @Override
    public String getName() {
        return "standard";
    }

    @Override
    public String build(MetricAnalysisResult result) {
        StringBuilder sb = new StringBuilder();

        sb.append("============================================================\n");
        sb.append("                    ОТЧЁТ ПО МЕТРИКАМ                       \n");
        sb.append("============================================================\n");
        sb.append("Вариант: Метрики приложения [Формат: Стандартный]\n\n");

        sb.append("------------------------------------------------------------\n");
        sb.append("1. Общая информация\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-35s %d\n", "Всего строк обработано:", result.getTotalLines()));
        sb.append(String.format("%-35s %d\n", "Корректных записей:", result.getValidLines()));
        sb.append(String.format("%-35s %d\n", "Некорректных строк:", result.getInvalidLinesCount()));

        if (!result.hasValidMetrics()) {
            sb.append("\nНет корректных данных для формирования детальной статистики.\n");
            appendErrors(sb, result);
            sb.append("============================================================\n");
            return sb.toString();
        }

        sb.append("\n------------------------------------------------------------\n");
        sb.append("2. Метрики по единицам измерения\n");
        sb.append("------------------------------------------------------------\n");
        for (Map.Entry<String, Integer> entry : result.getCountByUnit().entrySet()) {
            sb.append(String.format("%-20s %d\n", entry.getKey(), entry.getValue()));
        }

        sb.append("\n------------------------------------------------------------\n");
        sb.append("3. Метрики по уровням важности\n");
        sb.append("------------------------------------------------------------\n");
        for (Map.Entry<String, Integer> entry : result.getCountByLevel().entrySet()) {
            sb.append(String.format("%-20s %d\n", entry.getKey(), entry.getValue()));
        }
        sb.append(String.format(
                "\n%-35s %d (WARNING: %d, CRITICAL: %d)\n",
                "Всего требующих внимания:",
                result.getAttentionCount(),
                result.getWarningCount(),
                result.getCriticalCount()
        ));

        if (result.getMaxByUnit() != null && !result.getMaxByUnit().isEmpty()) {
            sb.append("\n------------------------------------------------------------\n");
            sb.append("4. Максимальные значения по единицам измерения\n");
            sb.append("------------------------------------------------------------\n");
            for (Map.Entry<String, Double> entry : result.getMaxByUnit().entrySet()) {
                sb.append(String.format(Locale.US, "%-20s %.2f %s\n", entry.getKey() + ":", entry.getValue(), entry.getKey()));
            }
        }

        if (result.getAvgByUnit() != null && !result.getAvgByUnit().isEmpty()) {
            sb.append("\n------------------------------------------------------------\n");
            sb.append("5. Средние значения по единицам измерения\n");
            sb.append("------------------------------------------------------------\n");
            for (Map.Entry<String, Double> entry : result.getAvgByUnit().entrySet()) {
                sb.append(String.format(Locale.US, "%-20s %.2f %s\n", entry.getKey() + ":", entry.getValue(), entry.getKey()));
            }
        }

        appendErrors(sb, result);
        sb.append("============================================================\n");

        return sb.toString();
    }

    private void appendErrors(StringBuilder sb, MetricAnalysisResult result) {
        sb.append("\n------------------------------------------------------------\n");
        sb.append("6. Некорректные строки\n");
        sb.append("------------------------------------------------------------\n");
        if (result.getErrorLines() == null || result.getErrorLines().isEmpty()) {
            sb.append("Некорректных строк нет.\n");
        } else {
            for (InvalidLine error : result.getErrorLines()) {
                sb.append("Строчка ").append(error.getLineNumber()).append(": ").append(error.getLine()).append("\n");
                sb.append("Причина: ").append(error.getReason()).append("\n");
            }
        }
    }
}
