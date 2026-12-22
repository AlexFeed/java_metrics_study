package test.strategy;

import org.springframework.stereotype.Component;
import test.analysis.Analyzer;
import test.exception.UnknownStrategyException;
import test.report.ReportBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class StrategyRegistry {

    private final Map<StrategyKey, Analyzer<?, ?>> analyzers = new HashMap<>();
    private final Map<StrategyKey, ReportBuilder<?>> reportBuilders = new HashMap<>();

    public StrategyRegistry(List<Analyzer<?, ?>> analyzerList,
                            List<ReportBuilder<?>> reportBuilderList) {
        for (Analyzer<?, ?> analyzer : analyzerList) {
            registerAnalyzer(analyzer);
        }
        for (ReportBuilder<?> reportBuilder : reportBuilderList) {
            registerReportBuilder(reportBuilder);
        }
    }

    private void registerAnalyzer(Analyzer<?, ?> analyzer) {
        StrategyKey key = buildKey(analyzer.getGroup(), analyzer.getName(), StrategyType.ANALYZER, analyzer.getClass());
        Analyzer<?, ?> existing = analyzers.putIfAbsent(key, analyzer);
        if (existing != null) {
            throw new IllegalStateException(String.format(
                    "Обнаружен дубликат стратегии ANALYZER [%s:%s]: %s и %s",
                    key.group(), key.name(), existing.getClass().getName(), analyzer.getClass().getName()
            ));
        }
    }

    private void registerReportBuilder(ReportBuilder<?> reportBuilder) {
        StrategyKey key = buildKey(reportBuilder.getGroup(), reportBuilder.getName(), StrategyType.REPORT, reportBuilder.getClass());
        ReportBuilder<?> existing = reportBuilders.putIfAbsent(key, reportBuilder);
        if (existing != null) {
            throw new IllegalStateException(String.format(
                    "Обнаружен дубликат стратегии REPORT [%s:%s]: %s и %s",
                    key.group(), key.name(), existing.getClass().getName(), reportBuilder.getClass().getName()
            ));
        }
    }

    private StrategyKey buildKey(String rawGroup, String rawName, StrategyType type, Class<?> strategyClass) {
        String group = normalize(rawGroup);
        String name = normalize(rawName);
        if (group.isEmpty() || name.isEmpty()) {
            throw new IllegalStateException(
                    "Стратегия " + strategyClass.getName() + " должна задавать непустые group и name"
            );
        }
        return new StrategyKey(group, name, type);
    }

    @SuppressWarnings("unchecked")
    public <T, R> Analyzer<T, R> getAnalyzer(String group, String name) {
        StrategyKey key = new StrategyKey(normalize(group), normalize(name), StrategyType.ANALYZER);
        Analyzer<?, ?> strategy = analyzers.get(key);
        if (strategy == null) {
            throw new UnknownStrategyException(String.format(
                    "Стратегия анализа не найдена: group='%s', name='%s'", group, name
            ));
        }
        return (Analyzer<T, R>) strategy;
    }

    @SuppressWarnings("unchecked")
    public <R> ReportBuilder<R> getReportBuilder(String group, String name) {
        StrategyKey key = new StrategyKey(normalize(group), normalize(name), StrategyType.REPORT);
        ReportBuilder<?> strategy = reportBuilders.get(key);
        if (strategy == null) {
            throw new UnknownStrategyException(String.format(
                    "Стратегия отчёта не найдена: group='%s', name='%s'", group, name
            ));
        }
        return (ReportBuilder<R>) strategy;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
