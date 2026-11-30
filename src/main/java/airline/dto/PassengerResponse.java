package airline.dto;

public record PassengerResponse( int id, String firstName, String lastName, String email, String passportMasked) {
}
