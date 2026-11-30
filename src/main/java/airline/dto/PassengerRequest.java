package airline.dto;

public record PassengerRequest(String firstName, String lastName, String email, String passportNumber) {
}
