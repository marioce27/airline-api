package airline.exception;

public class DuplicateFlightNumberException extends RuntimeException {

    private final String flightNumber;

    public DuplicateFlightNumberException(String flightNumber) {
        super("There is already a flight with the number " + flightNumber + ".");
        this.flightNumber = flightNumber;
    }

    public String getFlightNumber() {
        return flightNumber;
    }


}