package test.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.io.Serializable;

@Getter
@AllArgsConstructor
public class InvalidLine implements Serializable {
    private final int lineNumber;
    private final String line;
    private final String reason;
}
