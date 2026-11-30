package airline.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record NewFlight(

        @NotBlank
        @Pattern(regexp = "[A-Z]{2}\\d{3,4}")
        String flightNumber,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String origin,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String destination,

        @NotNull
        LocalDateTime departureTime,


        @Min(1)
        @Max(850)
        int totalSeats

){ }