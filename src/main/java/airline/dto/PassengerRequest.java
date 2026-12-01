package airline.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record PassengerRequest(@NotBlank String firstName, @NotBlank String lastName, @Email String email, @NotBlank String passportNumber) {
}
