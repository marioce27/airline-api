package airline.dto;

import airline.model.FlightStatus;

import java.time.LocalDateTime;

public record FlightPatch( LocalDateTime departureTime, FlightStatus status ) {}
