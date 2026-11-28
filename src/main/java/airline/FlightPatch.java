package airline;

import java.time.LocalDateTime;

public record FlightPatch( LocalDateTime departureTime, FlightStatus status ) {}
