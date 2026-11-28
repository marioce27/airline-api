package airline;

import java.time.LocalDateTime;

public record NewFlight(String flightNumber, String origin, String destination, LocalDateTime departureTime, int totalSeats){ }