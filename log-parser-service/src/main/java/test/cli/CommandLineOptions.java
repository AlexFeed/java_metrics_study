package test.cli;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CommandLineOptions {
    private final boolean parseMode;
    private final boolean showReportMode;
    private final boolean help;
    private final String jsonPath;
    private final String reportPath;
    private final String host;
    private final int port;
    private final String group;
    private final String analysis;
    private final String reportFormat;
}
