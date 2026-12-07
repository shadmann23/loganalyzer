package logguard;

public class InvalidLogFormatException extends Exception {
    public InvalidLogFormatException(String message) {
        super(message);
    }
}