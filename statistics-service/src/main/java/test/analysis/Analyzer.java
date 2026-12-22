package test.analysis;

import java.util.List;

public interface Analyzer<T, R> {
    String getGroup();

    String getName();

    R analyze(List<T> records);
}
