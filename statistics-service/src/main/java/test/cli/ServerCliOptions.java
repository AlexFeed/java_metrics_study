package test.cli;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ServerCliOptions {
    private final int port;
    private final boolean listStrategies;
    private final boolean help;
}
