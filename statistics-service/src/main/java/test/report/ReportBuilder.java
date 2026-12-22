package test.report;

public interface ReportBuilder<R> {
    String getGroup();

    String getName();

    String build(R result);
}
