package test.strategy;

public record StrategyKey(
        String group,
        String name,
        StrategyType type
) {}
