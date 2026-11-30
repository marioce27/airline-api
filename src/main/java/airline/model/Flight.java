package airline.model;

import java.time.LocalDateTime;

public record Flight(int id	, String flightNumber, String origin , String destination, LocalDateTime departureTime, int totalSeats, FlightStatus status) { }
