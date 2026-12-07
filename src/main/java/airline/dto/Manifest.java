package airline.dto;

import java.time.LocalDateTime;
import java.util.List;

public record Manifest(
        Integer flightId,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureTime,
        int passengerCount,
        List<ManifestEntry> passengers
) {}