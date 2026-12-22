package test.exception;

public class UnknownStrategyException extends RuntimeException {
    public UnknownStrategyException(String message) {
        super(message);
    }
}
