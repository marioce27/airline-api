package airline.exception;


//Used for "Not Found"

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
