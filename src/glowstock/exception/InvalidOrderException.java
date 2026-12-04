package glowstock.exception;

// Custom Exception & Inheritance: checked exception turunan Exception untuk validasi input order
public class InvalidOrderException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidOrderException(String message) {
        super(message);
    }

    public InvalidOrderException(String message, Throwable cause) {
        super(message, cause);
    }
}
